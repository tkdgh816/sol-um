package io.github.tkdgh816.solum.controller.catalog;

import java.util.Arrays;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import io.github.tkdgh816.solum.domain.catalog.SearchKind;
import io.github.tkdgh816.solum.domain.catalog.SearchSort;
import io.github.tkdgh816.solum.domain.common.NotFoundException;
import io.github.tkdgh816.solum.dto.response.AlbumDetailResponse;
import io.github.tkdgh816.solum.dto.response.PageResponse;
import io.github.tkdgh816.solum.dto.response.TrackResponse;
import io.github.tkdgh816.solum.service.catalog.CatalogService;
import io.github.tkdgh816.solum.service.chill.ChillService;
import io.github.tkdgh816.solum.service.chillmap.ChillMapService;

@Controller
public class CatalogController {

	private static final int MAX_QUERY = 100;
	private static final int MAX_ARTIST = 255;
	private static final int MAX_PAGE = 5_000;
	private static final int PREVIEW_SIZE = 10;
	private static final int PAGE_SIZE = 20;

	/** 곡 찾기 첫 화면에 보여 주는 갈래 하나입니다. */
	public record Section(SearchKind kind, PageResponse<?> page) {
	}

	private final CatalogService catalog;
	private final ChillService chills;
	private final ChillMapService maps;

	public CatalogController(CatalogService catalog, ChillService chills, ChillMapService maps) {
		this.catalog = catalog;
		this.chills = chills;
		this.maps = maps;
	}

	/** 검색어가 없으면 감상이 최근 남겨진 수록곡에서 소름이 모인 순간을 보여 줍니다. 순간이 하나도 없으면 수록곡 목록을 보여 줍니다. */
	@GetMapping("/")
	public String home(@RequestParam(defaultValue = "") String q, Model model) {
		String query = query(q);
		model.addAttribute("q", query);
		if (query.isEmpty()) {
			List<TrackResponse> recent = chills.recentTracks();
			model.addAttribute("recent", recent);
			model.addAttribute("moments", maps.moments(recent));
		} else {
			model.addAttribute("sections", Arrays.stream(SearchKind.values())
					.map(kind -> new Section(kind, search(kind, query, null, SearchSort.CHILLS, 0, PREVIEW_SIZE)))
					.toList());
		}
		return "home";
	}

	/** 갈래 하나의 결과입니다. artist가 있으면 그 아티스트의 수록곡입니다. 다음 쪽은 화면이 rows로 이어 붙입니다. */
	@GetMapping("/search/{kind}")
	public String results(@PathVariable String kind, @RequestParam(defaultValue = "") String q,
			@RequestParam(required = false) String artist, @RequestParam(required = false) String sort, Model model) {
		fill(kind, q, artist, sort, 0, model);
		return "results";
	}

	@GetMapping("/search/{kind}/rows")
	public String rows(@PathVariable String kind, @RequestParam(defaultValue = "") String q,
			@RequestParam(required = false) String artist, @RequestParam(required = false) String sort,
			@RequestParam(defaultValue = "0") int page, Model model) {
		fill(kind, q, artist, sort, page, model);
		return "results :: rows";
	}

	private void fill(String kind, String q, String artist, String sort, int page, Model model) {
		SearchKind found = SearchKind.of(kind).orElseThrow(NotFoundException::new);
		String query = query(q);
		String only = found == SearchKind.TRACKS && artist != null && !artist.isBlank()
				? artist.substring(0, Math.min(artist.length(), MAX_ARTIST))
				: null;
		SearchSort order = SearchSort.of(sort);
		int current = Math.clamp(page, 0, MAX_PAGE);
		model.addAttribute("kind", found);
		model.addAttribute("q", query);
		model.addAttribute("artist", only);
		model.addAttribute("sort", order.param());
		model.addAttribute("page", current);
		model.addAttribute("result", search(found, query, only, order, current * PAGE_SIZE, PAGE_SIZE));
	}

	private PageResponse<?> search(SearchKind kind, String query, String artist, SearchSort sort, int offset,
			int size) {
		return switch (kind) {
			case TRACKS -> catalog.searchTracks(query, artist, sort, offset, size);
			case ARTISTS -> catalog.searchArtists(query, sort, offset, size);
			case ALBUMS -> catalog.searchAlbums(query, sort, offset, size);
		};
	}

	private static String query(String q) {
		String query = q.strip();
		return query.substring(0, Math.min(query.length(), MAX_QUERY));
	}

	@GetMapping("/me/chills")
	public String myChills() {
		return "my-chills";
	}

	@GetMapping("/admin")
	public String admin() {
		return "admin";
	}

	@GetMapping("/albums/{id}")
	public String album(@PathVariable long id, Model model) {
		AlbumDetailResponse detail = catalog.album(id);
		model.addAttribute("album", detail.album());
		model.addAttribute("tracks", detail.tracks());
		return "album";
	}

	@GetMapping("/tracks/{id}")
	public String room(@PathVariable long id, Model model) {
		model.addAttribute("track", catalog.track(id));
		return "room";
	}
}
