package com.happyzerojun.dealcheck.web;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/** 없는 상품 번호로 들어오면 500 대신 404 로 답한다. */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class ItemNotFoundException extends RuntimeException {
    public ItemNotFoundException() {
        super("없는 상품");
    }
}
