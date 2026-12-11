package com.example.demo.explore;

import java.util.List;
import java.util.Set;
import java.util.stream.IntStream;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class RecipeListController {

    private static final int PAGE_SIZE = 6;
    private static final int MAX_KEYWORD_LENGTH = 100;
    private static final Set<String> VALID_SORTS = Set.of("newest", "oldest", "title");

    private final RecipeSearchRepository repository;

    public RecipeListController(RecipeSearchRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/recipes")
    public String list(@RequestParam(defaultValue = "") String q,
                       @RequestParam(required = false) List<Integer> categoryIds,
                       @RequestParam(defaultValue = "newest") String sort,
                       @RequestParam(defaultValue = "1") int page,
                       Model model) {

        //membersihkan input dari URL
        String keyword = q.strip();
        if (keyword.length() > MAX_KEYWORD_LENGTH) {
            keyword = keyword.substring(0, MAX_KEYWORD_LENGTH);
        }
        List<Integer> selectedIds = categoryIds == null ? List.of() : categoryIds.stream().distinct().toList();
        String safeSort = VALID_SORTS.contains(sort) ? sort : "newest";

        //menghitum paginasi.
        //total dihitung dulu agar nomor halaman bisa dikoreksi.
        int total = repository.count(keyword, selectedIds);
        int totalPages = Math.max(1, (int) Math.ceil(total / (double) PAGE_SIZE));
        int currentPage = Math.min(Math.max(page, 1), totalPages);   // jaga di rentang 1..totalPages
        int offset = (currentPage - 1) * PAGE_SIZE;

        //mengambil data dr satu halaman
        List<RecipeCard> recipes = repository.search(keyword, selectedIds, safeSort, PAGE_SIZE, offset);

        //maksimal 5 nomor di sekitar halaman aktif
        int start = Math.max(1, currentPage - 2);
        int end = Math.min(totalPages, start + 4);
        start = Math.max(1, end - 4);
        List<Integer> pageNumbers = IntStream.rangeClosed(start, end).boxed().toList();

        //mengirim datake template
        model.addAttribute("recipes", recipes);
        model.addAttribute("categories", repository.findAllCategories());
        model.addAttribute("q", keyword);
        model.addAttribute("selectedIds", selectedIds);
        model.addAttribute("sort", safeSort);
        model.addAttribute("page", currentPage);
        model.addAttribute("totalPages", totalPages);
        model.addAttribute("total", total);
        model.addAttribute("pageNumbers", pageNumbers);
        return "recipes/list";
    }
}
