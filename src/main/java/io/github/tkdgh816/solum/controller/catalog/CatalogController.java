package io.github.tkdgh816.solum.controller.catalog;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import io.github.tkdgh816.solum.dto.response.AlbumDetailResponse;
import io.github.tkdgh816.solum.service.catalog.CatalogService;
import io.github.tkdgh816.solum.service.chill.ChillService;

@Controller
public class CatalogController {

	private static final int MAX_QUERY = 100;
	private static final int MAX_PAGE = 5_000;

	private final CatalogService catalog;
	private final ChillService chills;

	public CatalogController(CatalogService catalog, ChillService chills) {
		this.catalog = catalog;
		this.chills = chills;
	}

	@GetMapping("/")
	public String home(@RequestParam(defaultValue = "") String q, @RequestParam(defaultValue = "0") int trackPage,
			@RequestParam(defaultValue = "0") int albumPage, Model model) {
		String query = q.strip();
		query = query.substring(0, Math.min(query.length(), MAX_QUERY));
		int tracks = Math.clamp(trackPage, 0, MAX_PAGE);
		int albums = Math.clamp(albumPage, 0, MAX_PAGE);
		model.addAttribute("q", query);
		model.addAttribute("trackPage", tracks);
		model.addAttribute("albumPage", albums);
		if (query.isEmpty()) {
			model.addAttribute("recent", chills.recentTracks());
		} else {
			model.addAttribute("tracks", catalog.searchTracks(query, tracks));
			model.addAttribute("albums", catalog.searchAlbums(query, albums));
		}
		return "home";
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
