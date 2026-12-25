package com.chengtai.fashionmgmt.module.st.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.chengtai.fashionmgmt.module.st.entity.StWarehouse;
import org.apache.ibatis.annotations.Mapper;

/** 仓库管理持久层。 */
@Mapper
public interface StWarehouseMapper extends BaseMapper<StWarehouse> {

    /** 取第一个启用中的成品库（wh_type=3、status=1），主键升序取第一条。 */
    StWarehouse findFirstEnabledFinished();

    /** 在指定公司内取第一个启用中的成品库，避免跨公司兜底到其他公司的仓库。 */
    StWarehouse findFirstEnabledFinishedByCompany(@org.apache.ibatis.annotations.Param("companyId") Long companyId);

    /** 取默认启用的虚拟仓；采购到货未指定仓库时兜底。 */
    StWarehouse findDefaultVirtual();

    /** 在指定公司内取默认启用的虚拟仓。 */
    StWarehouse findDefaultVirtualByCompany(@org.apache.ibatis.annotations.Param("companyId") Long companyId);
}
