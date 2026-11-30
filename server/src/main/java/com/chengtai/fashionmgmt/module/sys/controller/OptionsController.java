package com.chengtai.fashionmgmt.module.sys.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.common.enums.EnumRegistry;
import com.chengtai.fashionmgmt.module.sys.entity.SysCommon;
import com.chengtai.fashionmgmt.module.sys.mapper.SysCommonMapper;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * 统一选项接口：业务状态取代码枚举，业务选项取公共信息管理(t_sys_common)字典。
 * 前端下拉框一律从这里取值，不再写死。
 */
@Tag(name = "统一选项")
@RestController
@RequestMapping("/api/sys/options")
@RequiredArgsConstructor
public class OptionsController {

    private static final Pattern NUMBER = Pattern.compile("-?\\d+");

    private final EnumRegistry enumRegistry;
    private final SysCommonMapper commonMapper;

    /** 一次性返回全部枚举与字典选项，前端登录后加载一次即可。 */
    @GetMapping
    public Result<Map<String, Object>> all() {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("enums", enumRegistry.all());
        data.put("dicts", dictionaries());
        return Result.success(data);
    }

    /** 按 t_sys_common 组装字典：key 为 dict_type，值为按 sort_no 排序的启用项。 */
    private Map<String, List<Map<String, Object>>> dictionaries() {
        QueryWrapper<SysCommon> wrapper = new QueryWrapper<>();
        wrapper.eq("status", 1).eq("is_del", 0)
                .orderByAsc("dict_type").orderByAsc("sort_no").orderByAsc("dict_id");
        List<SysCommon> rows = commonMapper.selectList(wrapper);
        Map<String, List<Map<String, Object>>> dicts = new LinkedHashMap<>();
        for (SysCommon row : rows) {
            List<Map<String, Object>> list = dicts.computeIfAbsent(row.getDictType(), key -> new ArrayList<>());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("value", typedValue(row.getDictCode()));
            item.put("label", row.getDictName());
            list.add(item);
        }
        return dicts;
    }

    /** 数字编码转为 Integer，其余保持字符串，便于前端与数值字段直接比较。 */
    private Object typedValue(String code) {
        if (code != null && NUMBER.matcher(code.trim()).matches()) {
            return Integer.valueOf(code.trim());
        }
        return code;
    }
}
