package com.happyzerojun.dealcheck.web;

import com.happyzerojun.dealcheck.collect.PriceCollector;
import com.happyzerojun.dealcheck.compare.NaverShoppingClient;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;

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
        model.addAttribute("autoCollect", collector.enabled());
        return "list";
    }

    @PostMapping("/items")
    public String add(@RequestParam String input,
                      @RequestParam(required = false) String name,
                      @RequestParam(required = false) String brand,
                      @RequestParam(required = false) Integer paidPrice,
                      RedirectAttributes ra) {
        try {
            WatchService.Registered r = service.register(input, name, brand, paidPrice);
            ra.addFlashAttribute("msg", r.message());
            return "redirect:/items/" + r.itemId();
        } catch (IllegalArgumentException | IllegalStateException e) {
            ra.addFlashAttribute("err", e.getMessage());
            return "redirect:/";
        }
    }

    @GetMapping("/items/{id}")
    public String detail(@PathVariable Long id, Model model) {
        ItemView view = service.viewOf(id).orElseThrow(ItemNotFoundException::new);
        model.addAttribute("v", view);
        model.addAttribute("naverEnabled", naver.enabled());
        model.addAttribute("autoCollect", collector.enabled());
        // 네이버 API 는 상세 화면을 열 때만 부른다 (목록에서 상품마다 부르면 호출 수가 늘어난다). 결과는 저장하지 않는다.
        model.addAttribute("offers", naver.cheapestElsewhere(view.searchQuery()).orElse(null));
        return "detail";
    }

    @PostMapping("/items/{id}/prices")
    public String recordPrice(@PathVariable Long id,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate capturedOn,
                              @RequestParam(required = false) Integer normalPrice,
                              @RequestParam(required = false) Integer salePrice,
                              RedirectAttributes ra) {
        try {
            ra.addFlashAttribute("msg", service.recordPrice(id, capturedOn, normalPrice, salePrice));
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("err", e.getMessage());
        }
        return "redirect:/items/" + id;
    }

    @PostMapping("/items/{id}/info")
    public String info(@PathVariable Long id, @RequestParam(required = false) String name,
                       @RequestParam(required = false) String brand) {
        service.updateInfo(id, name, brand);
        return "redirect:/items/" + id;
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
        if (!collector.enabled()) {
            ra.addFlashAttribute("err", "자동 수집이 꺼져 있습니다. 켜는 방법과 위험은 README 6절을 보세요.");
        } else {
            ra.addFlashAttribute("msg", "수집: " + collector.collectAllToday().summary());
        }
        return "redirect:/";
    }
}
