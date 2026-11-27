package com.happyzerojun.dealcheck.collect;

public record CollectResult(int saved, int skipped, int failed, String lastError) {
    public String summary() {
        return "새로 저장 " + saved + "건, 이미 있음 " + skipped + "건, 실패 " + failed + "건"
                + (lastError == null ? "" : " (마지막 오류: " + lastError + ")");
    }
}
