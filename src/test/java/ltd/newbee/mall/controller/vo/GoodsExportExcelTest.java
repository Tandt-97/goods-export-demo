package ltd.newbee.mall.controller.vo;

import com.alibaba.excel.EasyExcel;
import com.alibaba.excel.context.AnalysisContext;
import com.alibaba.excel.event.AnalysisEventListener;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * 导出 Excel 文件结构测试：使用 EasyExcel 写内存字节流后再读回校验，不落盘、不依赖网络。
 * <p>
 * 覆盖场景：空结果仅 7 列表头 0 数据行；3 行数据时列顺序与表头文案固定。
 *
 * @author tianyl
 */
class GoodsExportExcelTest {

    private static final List<String> EXPECTED_HEAD = Arrays.asList(
            "商品编号", "名称", "分类", "售价", "库存", "上架状态", "创建时间");

    /**
     * 读回 xlsx，同时收集表头与数据行
     */
    private static class SheetReadResult {
        List<String> head = new ArrayList<>();
        List<Map<Integer, String>> data = new ArrayList<>();
    }

    private SheetReadResult readBack(byte[] bytes) {
        SheetReadResult result = new SheetReadResult();
        AnalysisEventListener<Map<Integer, String>> listener = new AnalysisEventListener<Map<Integer, String>>() {
            @Override
            public void invokeHeadMap(Map<Integer, String> headMap, AnalysisContext context) {
                // 表头回调，按列下标收集表头文案
                headMap.forEach((idx, value) -> result.head.add(idx, value));
            }

            @Override
            public void invoke(Map<Integer, String> row, AnalysisContext context) {
                result.data.add(row);
            }

            @Override
            public void doAfterAllAnalysed(AnalysisContext context) {
                // no-op
            }
        };
        EasyExcel.read(new ByteArrayInputStream(bytes), listener).sheet().doRead();
        return result;
    }

    @Test
    @DisplayName("空结果导出：仅 7 列表头，0 数据行")
    void testEmptyExportOnlyHeader() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        EasyExcel.write(out, GoodsExportVO.class).sheet("商品").doWrite(new ArrayList<GoodsExportVO>());

        SheetReadResult result = readBack(out.toByteArray());

        assertEquals(EXPECTED_HEAD, result.head);
        assertEquals(7, result.head.size());
        assertEquals(0, result.data.size());
    }

    @Test
    @DisplayName("3 行数据导出：表头固定 7 列，数据行数与列值正确")
    void testThreeRowsExport() {
        List<GoodsExportVO> rows = new ArrayList<>();
        for (long i = 1; i <= 3; i++) {
            GoodsExportVO vo = new GoodsExportVO();
            vo.setGoodsId(i);
            vo.setGoodsName("商品" + i);
            vo.setCategoryName(i == 3 ? "-" : "iPhone");
            vo.setSellingPrice((int) (1000 * i));
            vo.setStockNum((int) (10 * i));
            vo.setGoodsSellStatus(i % 2 == 1 ? "销售中" : "已下架");
            vo.setCreateTime("2020-10-14 10:32:55");
            rows.add(vo);
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        EasyExcel.write(out, GoodsExportVO.class).sheet("商品").doWrite(rows);

        SheetReadResult result = readBack(out.toByteArray());

        assertEquals(EXPECTED_HEAD, result.head);
        assertEquals(3, result.data.size());
        // 抽查首行 7 列顺序：编号/名称/分类/售价/库存/状态/时间
        Map<Integer, String> first = result.data.get(0);
        assertEquals("1", first.get(0));
        assertEquals("商品1", first.get(1));
        assertEquals("iPhone", first.get(2));
        assertEquals("1000", first.get(3));
        assertEquals("10", first.get(4));
        assertEquals("销售中", first.get(5));
        assertEquals("2020-10-14 10:32:55", first.get(6));
        // 第三行分类为脏数据占位 "-"
        assertEquals("-", result.data.get(2).get(2));
    }
}
