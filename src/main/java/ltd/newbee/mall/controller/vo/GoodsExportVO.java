package ltd.newbee.mall.controller.vo;

import com.alibaba.excel.annotation.ExcelProperty;
import com.alibaba.excel.annotation.write.style.ColumnWidth;

import java.io.Serializable;

/**
 * 商品导出 Excel 行模型，固定 7 列顺序与表头
 *
 * @author tianyl
 */
@ColumnWidth(20)
public class GoodsExportVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @ExcelProperty(value = "商品编号", index = 0)
    private Long goodsId;

    @ExcelProperty(value = "名称", index = 1)
    private String goodsName;

    @ExcelProperty(value = "分类", index = 2)
    private String categoryName;

    @ExcelProperty(value = "售价", index = 3)
    private Integer sellingPrice;

    @ExcelProperty(value = "库存", index = 4)
    private Integer stockNum;

    @ExcelProperty(value = "上架状态", index = 5)
    private String goodsSellStatus;

    @ExcelProperty(value = "创建时间", index = 6)
    private String createTime;

    public Long getGoodsId() {
        return goodsId;
    }

    public void setGoodsId(Long goodsId) {
        this.goodsId = goodsId;
    }

    public String getGoodsName() {
        return goodsName;
    }

    public void setGoodsName(String goodsName) {
        this.goodsName = goodsName;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
    }

    public Integer getSellingPrice() {
        return sellingPrice;
    }

    public void setSellingPrice(Integer sellingPrice) {
        this.sellingPrice = sellingPrice;
    }

    public Integer getStockNum() {
        return stockNum;
    }

    public void setStockNum(Integer stockNum) {
        this.stockNum = stockNum;
    }

    public String getGoodsSellStatus() {
        return goodsSellStatus;
    }

    public void setGoodsSellStatus(String goodsSellStatus) {
        this.goodsSellStatus = goodsSellStatus;
    }

    public String getCreateTime() {
        return createTime;
    }

    public void setCreateTime(String createTime) {
        this.createTime = createTime;
    }
}
