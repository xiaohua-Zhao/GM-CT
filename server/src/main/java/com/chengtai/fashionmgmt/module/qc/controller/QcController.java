package com.chengtai.fashionmgmt.module.qc.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.chengtai.fashionmgmt.common.Result;
import com.chengtai.fashionmgmt.module.pl.entity.PlTask;
import com.chengtai.fashionmgmt.module.qc.dto.QcInspectionRequest;
import com.chengtai.fashionmgmt.module.qc.dto.QcRepairRequest;
import com.chengtai.fashionmgmt.module.qc.entity.QcDefect;
import com.chengtai.fashionmgmt.module.qc.entity.QcRecord;
import com.chengtai.fashionmgmt.module.qc.entity.QcRepair;
import com.chengtai.fashionmgmt.module.qc.service.QcService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 生产质检与返修接口。 */
@Tag(name = "质检管理")
@RestController
@RequestMapping("/api/qc")
@RequiredArgsConstructor
public class QcController {
    private final QcService service;

    @Operation(summary = "质检记录分页")
    @GetMapping("/records/page")
    public Result<IPage<QcRecord>> page(@RequestParam(defaultValue = "1") long current,
                                        @RequestParam(defaultValue = "10") long size,
                                        @RequestParam(required = false) String keyword,
                                        @RequestParam Map<String, Object> filters) {
        return Result.success(service.pageWithFilters(current, size, keyword, "qc_no", filters));
    }

    @Operation(summary = "质检记录详情")
    @GetMapping("/records/{id}")
    public Result<Map<String, Object>> detail(@PathVariable Long id) {
        QcRecord record = service.findById(id);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("record", record);
        result.put("repairs", service.repairs(id));
        return Result.success(result);
    }

    @Operation(summary = "可质检任务")
    @GetMapping("/tasks/eligible")
    public Result<List<PlTask>> eligibleTasks() {
        return Result.success(service.eligibleTasks());
    }

    @Operation(summary = "缺陷字典")
    @GetMapping("/defects")
    public Result<List<QcDefect>> defects() {
        return Result.success(service.defects());
    }

    @Operation(summary = "提交抽检")
    @PostMapping("/records")
    public Result<QcRecord> inspect(@RequestBody QcInspectionRequest request) {
        return Result.success("质检完成", service.inspect(request));
    }

    @Operation(summary = "返修处理与复检")
    @PostMapping("/repairs/{id}/process")
    public Result<QcRepair> processRepair(@PathVariable Long id, @RequestBody QcRepairRequest request) {
        return Result.success("返修处理已保存", service.processRepair(id, request));
    }
}
