package com.happyzerojun.dealcheck.web;

import com.happyzerojun.dealcheck.collect.PriceCollector;
import com.happyzerojun.dealcheck.compare.NaverShoppingClient;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class WatchController {

    private final WatchService service;
    private final PriceCollector collector;
    private final NaverShoppingClient naver;

    public WatchController(WatchService service, PriceCollector collector, NaverShoppingClient naver) {
        this.service = service;
        this.collector = collector;
        this.naver = naver;
    }

    @GetMapping("/")
    public String list(Model model) {
        model.addAttribute("views", service.listViews());
        return "list";
    }

    @PostMapping("/items")
    public String add(@RequestParam String input, @RequestParam(required = false) Integer paidPrice,
                      RedirectAttributes ra) {
        try {
            ra.addFlashAttribute("msg", service.register(input, paidPrice));
        } catch (IllegalArgumentException | IllegalStateException e) {
            ra.addFlashAttribute("err", e.getMessage());
        }
        return "redirect:/";
    }

    @GetMapping("/items/{id}")
    public String detail(@PathVariable Long id, Model model) {
        ItemView view = service.viewOf(id).orElseThrow(() -> new IllegalArgumentException("없는 상품"));
        model.addAttribute("v", view);
        model.addAttribute("naverEnabled", naver.enabled());
        // 네이버 API 는 상세 화면을 열 때만 부른다 (목록에서 상품마다 부르면 호출 수가 늘어난다).
        model.addAttribute("offers", naver.cheapestElsewhere(view.searchQuery()).orElse(null));
        return "detail";
    }

    @PostMapping("/items/{id}/paid")
    public String paid(@PathVariable Long id, @RequestParam(required = false) Integer paidPrice) {
        service.setPaidPrice(id, paidPrice);
        return "redirect:/items/" + id;
    }

    @PostMapping("/items/{id}/delete")
    public String delete(@PathVariable Long id) {
        service.delete(id);
        return "redirect:/";
    }

    @PostMapping("/collect")
    public String collectNow(RedirectAttributes ra) {
        ra.addFlashAttribute("msg", "수집: " + collector.collectAllToday().summary());
        return "redirect:/";
    }
}
