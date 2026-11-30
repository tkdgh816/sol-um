"""Import the bundled catalog into solum. From the project root:

    python -m pip install "PyMySQL[rsa]>=1.1,<2"
    python scripts/import_catalog.py --user root --port 3306

Use the host port published by Docker. Enter the password at the prompt, or set
SOLUM_DB_PASSWORD for a non-interactive run. The existing solum schema must
contain the three catalog tables. On the original schema the first run needs
ALTER privileges to add nullable import keys. Existing track keys are skipped.
"""

import argparse
import csv
import getpass
import hashlib
import os
import sys
from dataclasses import dataclass
from pathlib import Path

import pymysql


DEFAULT_CSV = Path(__file__).resolve().parents[1] / "src/main/resources/catalog/album_tracks.csv"
LIMITS = {
    "catalog_track_key": 64, "artist_credit": 255, "song_title": 255,
    "version_label": 100, "album_title": 255, "source_album_provider": 32,
    "source_album_id": 128, "youtube_video_id": 64,
}
ASCII_FIELDS = ("catalog_track_key", "source_album_provider", "source_album_id", "youtube_video_id")


@dataclass
class Track:
    key: str
    artist: str
    title: str
    song_key: bytes
    album_key: tuple | None
    album_title: str
    version: str | None
    video: str


def read_catalog(path):
    tracks = {}
    with path.open(encoding="utf-8-sig", newline="") as stream:
        reader = csv.DictReader(stream, strict=True)
        fields = reader.fieldnames or []
        if not LIMITS.keys() <= set(fields) or len(fields) != len(set(fields)):
            raise ValueError("Missing or duplicate CSV header. Expected: " + ", ".join(LIMITS))
        for row in reader:
            if None in row or None in row.values():
                raise ValueError(f"CSV line {reader.line_num}: incorrect number of fields")
            for field, limit in LIMITS.items():
                value = row[field]
                if len(value) > limit or "\0" in value:
                    raise ValueError(f"CSV line {reader.line_num}: invalid {field}")
            for field in ASCII_FIELDS:
                value = row[field]
                if value and (not value.isascii() or value.strip() != value):
                    raise ValueError(f"CSV line {reader.line_num}: invalid identifier {field}")
            key, artist, title, video = (row[f] for f in
                                         ("catalog_track_key", "artist_credit", "song_title", "youtube_video_id"))
            if key in tracks or not all(s.strip() for s in (key, artist, title, video)):
                raise ValueError(f"CSV line {reader.line_num}: duplicate key or missing required value ({key})")
            provider, album_id, album_title = (row[f] for f in
                                               ("source_album_provider", "source_album_id", "album_title"))
            if any((provider, album_id, album_title)) and not all((provider, album_id, album_title.strip())):
                raise ValueError(f"CSV line {reader.line_num}: incomplete album identity or title")
            # Exact UTF-8 comparison keeps distinct credits and titles separate.
            song_key = hashlib.sha256((artist + "\0" + title).encode("utf-8")).digest()
            album_key = (provider, album_id) if provider else None
            tracks[key] = Track(key, artist, title, song_key, album_key, album_title,
                                row["version_label"] or None, video)
    return tracks


# Each ALTER is atomic in InnoDB. A retry can resume between tables on older installations.
KEY_UPGRADES = {
    "songs": ("catalog_song_key", """
        ALTER TABLE songs ADD catalog_song_key BINARY(32) NULL,
        ADD UNIQUE KEY uq_songs_catalog (catalog_song_key)"""),
    "albums": ("source_album_provider", """
        ALTER TABLE albums ADD source_album_provider VARCHAR(32) CHARACTER SET ascii COLLATE ascii_bin NULL,
        ADD source_album_id VARCHAR(128) CHARACTER SET ascii COLLATE ascii_bin NULL,
        ADD UNIQUE KEY uq_albums_source (source_album_provider, source_album_id)"""),
    "album_tracks": ("catalog_track_key", """
        ALTER TABLE album_tracks ADD catalog_track_key VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NULL,
        ADD UNIQUE KEY uq_album_tracks_catalog (catalog_track_key)"""),
}


def ensure_import_keys(cursor):
    cursor.execute("""SELECT table_name, column_name FROM information_schema.columns
                      WHERE table_schema = 'solum' AND table_name IN ('songs','albums','album_tracks')""")
    columns = set(cursor.fetchall())
    for table in KEY_UPGRADES:
        if (table, "id") not in columns:
            raise ValueError(f"Missing solum.{table}. Initialize solum with schema.sql first.")
    for table, (column, ddl) in KEY_UPGRADES.items():
        if (table, column) not in columns:
            cursor.execute(ddl)


def insert_missing(cursor, tracks):
    cursor.execute("SELECT catalog_track_key FROM album_tracks WHERE catalog_track_key IS NOT NULL")
    existing = {key for key, in cursor}
    pending = [tracks[key] for key in sorted(tracks.keys() - existing)]
    if not pending:
        return 0, 0, 0

    cursor.execute("SELECT catalog_song_key, id FROM songs WHERE catalog_song_key IS NOT NULL")
    song_ids = dict(cursor.fetchall())
    cursor.execute("SELECT source_album_provider, source_album_id, id FROM albums WHERE source_album_provider IS NOT NULL")
    album_ids = {(provider, key): pk for provider, key, pk in cursor}
    new_songs, new_albums = {}, {}
    for track in pending:
        if track.song_key not in song_ids:
            new_songs[track.song_key] = track.title
        if track.album_key and track.album_key not in album_ids:
            # pending is in permanent track-key order, including when the CSV is reordered.
            new_albums.setdefault(track.album_key, track.album_title)

    if new_songs:
        cursor.executemany("INSERT INTO songs (catalog_song_key, title) VALUES (%s, %s)", list(new_songs.items()))
        cursor.execute("SELECT catalog_song_key, id FROM songs WHERE catalog_song_key IS NOT NULL")
        song_ids = dict(cursor.fetchall())
    if new_albums:
        cursor.executemany("INSERT INTO albums (source_album_provider, source_album_id, title) VALUES (%s, %s, %s)",
                           [(provider, key, title) for (provider, key), title in new_albums.items()])
        cursor.execute("SELECT source_album_provider, source_album_id, id FROM albums WHERE source_album_provider IS NOT NULL")
        album_ids = {(provider, key): pk for provider, key, pk in cursor}

    cursor.executemany("""INSERT INTO album_tracks
        (catalog_track_key, song_id, album_id, artist_credit, version_label, youtube_video_id)
        VALUES (%s, %s, %s, %s, %s, %s)""",
        [(track.key, song_ids[track.song_key], album_ids[track.album_key] if track.album_key else None,
          track.artist, track.version, track.video) for track in pending])
    return len(new_songs), len(new_albums), len(pending)


def main():
    parser = argparse.ArgumentParser(description="Import missing catalog tracks into the solum MySQL database.")
    parser.add_argument("--csv", type=Path, default=DEFAULT_CSV)
    parser.add_argument("--host", default="127.0.0.1")
    parser.add_argument("--port", type=int, default=3306)
    parser.add_argument("--user", default="root")
    args = parser.parse_args()
    tracks = read_catalog(args.csv)
    password = os.environ.get("SOLUM_DB_PASSWORD")
    if password is None:
        password = getpass.getpass("MySQL password: ")
    with pymysql.connect(host=args.host, port=args.port, user=args.user, password=password,
                         database="solum", charset="utf8mb4", autocommit=True) as db:
        with db.cursor() as cursor:
            # Connection-scoped lock covers upgrades and import; closing releases it even after failure.
            cursor.execute("SELECT GET_LOCK('solum.catalog_import', 120)")
            if cursor.fetchone()[0] != 1:
                raise RuntimeError("Could not obtain the catalog import lock. Retry later.")
            ensure_import_keys(cursor)
            db.begin()
            try:
                songs, albums, added = insert_missing(cursor, tracks)
                db.commit()
            except BaseException:
                db.rollback()
                raise
    print(f"Inserted songs={songs}, albums={albums}, album_tracks={added}. Skipped existing tracks={len(tracks)-added}.")


if __name__ == "__main__":
    try:
        main()
    except (OSError, ValueError, RuntimeError, csv.Error, pymysql.MySQLError) as error:
        sys.exit(str(error))
