package com.galpi.backend.page.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.galpi.backend.page.entity.BookPage;
import com.galpi.backend.page.entity.PageType;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ValidRecordPolicyTest {

    private static final String TWENTY = "가".repeat(20);
    private static final String NINETEEN = "가".repeat(19);

    @Test
    void 활동_속지의_TAR이_각각_20자_이상이면_유효하다() {
        assertThat(ValidRecordPolicy.isValidRecord(activity(TWENTY, TWENTY, TWENTY))).isTrue();
    }

    @Test
    void 하나라도_19자면_유효하지_않다() {
        assertThat(ValidRecordPolicy.isValidRecord(activity(NINETEEN, TWENTY, TWENTY))).isFalse();
        assertThat(ValidRecordPolicy.isValidRecord(activity(TWENTY, NINETEEN, TWENTY))).isFalse();
        assertThat(ValidRecordPolicy.isValidRecord(activity(TWENTY, TWENTY, NINETEEN))).isFalse();
    }

    @Test
    void 앞뒤_공백은_글자_수에서_뺀다() {
        assertThat(ValidRecordPolicy.isValidRecord(activity("   " + NINETEEN + "   ", TWENTY, TWENTY))).isFalse();
        assertThat(ValidRecordPolicy.isValidRecord(activity(" ".repeat(25), TWENTY, TWENTY))).isFalse();
    }

    @Test
    void 비어_있으면_유효하지_않다() {
        assertThat(ValidRecordPolicy.isValidRecord(activity(null, TWENTY, TWENTY))).isFalse();
    }

    @Test
    void 활동_속지가_아니면_유효하지_않다() {
        BookPage insight = BookPage.createEmpty(null, PageType.INSIGHT, 1);
        insight.writeContent(Map.of("motive", TWENTY, "discovery", TWENTY, "idea", TWENTY, "etc", TWENTY));

        assertThat(ValidRecordPolicy.isValidRecord(insight)).isFalse();
    }

    private BookPage activity(String task, String action, String result) {
        BookPage page = BookPage.createEmpty(null, PageType.ACTIVITY, 1);
        Map<String, String> content = new HashMap<>();
        content.put("task", task);
        content.put("action", action);
        content.put("result", result);
        page.writeContent(content);
        return page;
    }
}
