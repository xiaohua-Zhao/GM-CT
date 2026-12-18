package com.chengtai.fashionmgmt.module.wg.support;

import com.chengtai.fashionmgmt.common.BusinessValidationException;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 双月发薪周期工具。
 * <p>
 * 工厂两个月发一次工资，固定按奇数月起算：1-2 月、3-4 月、5-6 月、7-8 月、9-10 月、11-12 月。
 * 周期用起始月（YYYY-MM）唯一标识，结束月固定为起始月的次月。
 */
public final class WageCycle {

    private final String start;
    private final String end;
    private final String label;

    private WageCycle(String start, String end, String label) {
        this.start = start;
        this.end = end;
        this.label = label;
    }

    /** 周期起始月 YYYY-MM。 */
    public String getStart() { return start; }

    /** 周期结束月 YYYY-MM。 */
    public String getEnd() { return end; }

    /** 周期展示文案，如 2026年11-12月。 */
    public String getLabel() { return label; }

    /** 当前日期所属的双月周期。 */
    public static WageCycle current() {
        return fromStart(defaultStart(LocalDate.now()));
    }

    /** 根据日期取所属周期的起始月 YYYY-MM（偶数月归到上一个奇数月）。 */
    public static String defaultStart(LocalDate date) {
        int month = date.getMonthValue();
        int startMonth = (month % 2 == 1) ? month : month - 1;
        return date.getYear() + "-" + String.format("%02d", startMonth);
    }

    /** 按周期起始月构建周期；为空时取当前周期，非法或偶数月直接报业务校验错。 */
    public static WageCycle fromStart(String start) {
        if (start == null || start.isBlank()) {
            return current();
        }
        String value = start.trim();
        if (!value.matches("\\d{4}-(0[1-9]|1[0-2])")) {
            throw new BusinessValidationException("发薪周期起始月格式应为 yyyy-MM");
        }
        int month = Integer.parseInt(value.substring(5, 7));
        if (month % 2 == 0) {
            throw new BusinessValidationException("发薪周期起始月必须为奇数月（1、3、5、7、9、11）");
        }
        int year = Integer.parseInt(value.substring(0, 4));
        LocalDate startDate = LocalDate.of(year, month, 1);
        LocalDate endDate = startDate.plusMonths(1);
        String end = endDate.getYear() + "-" + String.format("%02d", endDate.getMonthValue());
        String label = year + "年" + month + "-" + endDate.getMonthValue() + "月";
        return new WageCycle(value, end, label);
    }

    /** 生成可选周期列表（按起始月倒序）：前后各若干年，用于页面周期下拉。 */
    public static List<WageCycle> options(int backYears, int forwardYears) {
        int currentYear = LocalDate.now().getYear();
        List<WageCycle> list = new ArrayList<>();
        for (int year = currentYear + forwardYears; year >= currentYear - backYears; year--) {
            for (int month = 11; month >= 1; month -= 2) {
                list.add(fromStart(year + "-" + String.format("%02d", month)));
            }
        }
        return list;
    }
}
