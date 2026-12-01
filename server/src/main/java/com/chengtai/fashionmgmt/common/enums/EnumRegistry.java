package com.chengtai.fashionmgmt.common.enums;

import jakarta.annotation.PostConstruct;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 枚举注册表：启动时把 BizEnums 下所有 CodeEnum 枚举转成前端可直接渲染的选项列表。
 */
@Component
public class EnumRegistry {

    private final Map<String, List<Map<String, Object>>> enums = new LinkedHashMap<>();

    /** 扫描 BizEnums 内部枚举，构造 name -> [{value,label}] 的只读注册表。 */
    @PostConstruct
    public void init() {
        for (Class<?> clazz : BizEnums.class.getDeclaredClasses()) {
            if (!clazz.isEnum() || !CodeEnum.class.isAssignableFrom(clazz)) {
                continue;
            }
            List<Map<String, Object>> items = new ArrayList<>();
            for (Object constant : clazz.getEnumConstants()) {
                CodeEnum codeEnum = (CodeEnum) constant;
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("value", codeEnum.getCode());
                item.put("label", codeEnum.getLabel());
                items.add(item);
            }
            String simpleName = clazz.getSimpleName();
            enums.put(key(simpleName), items);
            enums.put(simpleName.toUpperCase(), items);
        }
    }

    /** 把 OrderStatus / MsOrderStatus 转成 ORDER_STATUS / MS_ORDER_STATUS。 */
    private static String key(String simpleName) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < simpleName.length(); i++) {
            char c = simpleName.charAt(i);
            if (Character.isUpperCase(c) && i > 0 && Character.isLowerCase(simpleName.charAt(i - 1))) {
                builder.append('_');
            }
            builder.append(Character.toUpperCase(c));
        }
        return builder.toString();
    }

    /** 返回全部枚举选项，key 为枚举类名的大写形式。 */
    public Map<String, List<Map<String, Object>>> all() {
        return enums;
    }
}
