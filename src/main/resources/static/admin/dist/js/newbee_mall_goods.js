$(function () {
    $("#jqGrid").jqGrid({
        url: '/admin/goods/list',
        datatype: "json",
        postData: {
            // 筛选条件保存在 postData 中，翻页时不丢失
            goodsName: "",
            goodsSellStatus: "",
            goodsCategoryId: ""
        },
        colModel: [
            {label: '商品编号', name: 'goodsId', index: 'goodsId', width: 60, key: true},
            {label: '商品名', name: 'goodsName', index: 'goodsName', width: 120},
            {label: '分类', name: 'categoryName', index: 'categoryName', width: 100},
            {label: '商品简介', name: 'goodsIntro', index: 'goodsIntro', width: 120},
            {label: '商品图片', name: 'goodsCoverImg', index: 'goodsCoverImg', width: 120, formatter: coverImageFormatter},
            {label: '商品库存', name: 'stockNum', index: 'stockNum', width: 60},
            {label: '商品售价', name: 'sellingPrice', index: 'sellingPrice', width: 60},
            {
                label: '上架状态',
                name: 'goodsSellStatus',
                index: 'goodsSellStatus',
                width: 80,
                formatter: goodsSellStatusFormatter
            },
            {label: '创建时间', name: 'createTime', index: 'createTime', width: 60}
        ],
        height: 760,
        rowNum: 20,
        rowList: [20, 50, 80],
        styleUI: 'Bootstrap',
        loadtext: '信息读取中...',
        rownumbers: false,
        rownumWidth: 20,
        autowidth: true,
        multiselect: true,
        pager: "#jqGridPager",
        jsonReader: {
            root: "data.list",
            page: "data.currPage",
            total: "data.totalPage",
            records: "data.totalCount"
        },
        prmNames: {
            page: "page",
            rows: "limit",
            order: "order",
        },
        gridComplete: function () {
            //隐藏grid底部滚动条
            $("#jqGrid").closest(".ui-jqgrid-bdiv").css({"overflow-x": "hidden"});
        }
    });

    $(window).resize(function () {
        $("#jqGrid").setGridWidth($(".card-body").width());
    });

    function goodsSellStatusFormatter(cellvalue) {
        //商品上架状态 0-上架 1-下架
        if (cellvalue == 0) {
            return "<button type=\"button\" class=\"btn btn-block btn-success btn-sm\" style=\"width: 80%;\">销售中</button>";
        }
        if (cellvalue == 1) {
            return "<button type=\"button\" class=\"btn btn-block btn-secondary btn-sm\" style=\"width: 80%;\">已下架</button>";
        }
    }

    function coverImageFormatter(cellvalue) {
        return "<img src='" + cellvalue + "' height=\"80\" width=\"80\" alt='商品主图'/>";
    }

    // 三级分类联动：一级 -> 二级/三级（复用编辑页同一下拉数据接口）
    $('#levelOne').on('change', function () {
        var levelOneId = $(this).val();
        if (!levelOneId) {
            $('#levelTwo').html('<option value="">请选择二级分类</option>');
            $('#levelThree').html('<option value="">请选择三级分类</option>');
            return;
        }
        $.ajax({
            url: '/admin/categories/listForSelect?categoryId=' + levelOneId,
            type: 'GET',
            success: function (result) {
                if (result.resultCode == 200) {
                    var levelTwoSelect = '<option value="">请选择二级分类</option>';
                    var secondLevelCategories = result.data.secondLevelCategories || [];
                    for (var i = 0; i < secondLevelCategories.length; i++) {
                        levelTwoSelect += '<option value="' + secondLevelCategories[i].categoryId + '">'
                            + secondLevelCategories[i].categoryName + '</option>';
                    }
                    $('#levelTwo').html(levelTwoSelect);
                    var levelThreeSelect = '<option value="">请选择三级分类</option>';
                    var thirdLevelCategories = result.data.thirdLevelCategories || [];
                    for (var j = 0; j < thirdLevelCategories.length; j++) {
                        levelThreeSelect += '<option value="' + thirdLevelCategories[j].categoryId + '">'
                            + thirdLevelCategories[j].categoryName + '</option>';
                    }
                    $('#levelThree').html(levelThreeSelect);
                } else {
                    Swal.fire({text: result.message, icon: "error", iconColor: "#f05b72"});
                }
            },
            error: function () {
                Swal.fire({text: "操作失败", icon: "error", iconColor: "#f05b72"});
            }
        });
    });

    // 三级分类联动：二级 -> 三级
    $('#levelTwo').on('change', function () {
        var levelTwoId = $(this).val();
        if (!levelTwoId) {
            $('#levelThree').html('<option value="">请选择三级分类</option>');
            return;
        }
        $.ajax({
            url: '/admin/categories/listForSelect?categoryId=' + levelTwoId,
            type: 'GET',
            success: function (result) {
                if (result.resultCode == 200) {
                    var levelThreeSelect = '<option value="">请选择三级分类</option>';
                    var thirdLevelCategories = result.data.thirdLevelCategories || [];
                    for (var i = 0; i < thirdLevelCategories.length; i++) {
                        levelThreeSelect += '<option value="' + thirdLevelCategories[i].categoryId + '">'
                            + thirdLevelCategories[i].categoryName + '</option>';
                    }
                    $('#levelThree').html(levelThreeSelect);
                } else {
                    Swal.fire({text: result.message, icon: "error", iconColor: "#f05b72"});
                }
            },
            error: function () {
                Swal.fire({text: "操作失败", icon: "error", iconColor: "#f05b72"});
            }
        });
    });

});

/**
 * 收集筛选区三个条件（与列表查询、导出同源同值）
 * 必须选到第三级才作为分类查询条件，停留在一级/二级按未选择处理
 */
function getGoodsFilterParams() {
    return {
        goodsName: $('#goodsName').val() || "",
        goodsSellStatus: $('#goodsSellStatus').val() || "",
        goodsCategoryId: $('#levelThree').val() || ""
    };
}

/**
 * 按筛选条件查询并回到第 1 页
 */
function searchGoodsList() {
    var params = getGoodsFilterParams();
    $("#jqGrid").jqGrid('setGridParam', {
        page: 1,
        postData: {
            goodsName: params.goodsName,
            goodsSellStatus: params.goodsSellStatus,
            goodsCategoryId: params.goodsCategoryId
        }
    }).trigger("reloadGrid");
}

/**
 * 按当前筛选条件同步导出 Excel
 */
function exportGoods() {
    var params = getGoodsFilterParams();
    window.location.href = '/admin/goods/export?goodsName=' + encodeURIComponent(params.goodsName)
        + '&goodsSellStatus=' + encodeURIComponent(params.goodsSellStatus)
        + '&goodsCategoryId=' + encodeURIComponent(params.goodsCategoryId);
}

/**
 * jqGrid重新加载
 */
function reload() {
    initFlatPickr();
    var page = $("#jqGrid").jqGrid('getGridParam', 'page');
    $("#jqGrid").jqGrid('setGridParam', {
        page: page
    }).trigger("reloadGrid");
}

/**
 * 添加商品
 */
function addGoods() {
    window.location.href = "/admin/goods/edit";
}

/**
 * 修改商品
 */
function editGoods() {
    var id = getSelectedRow();
    if (id == null) {
        return;
    }
    window.location.href = "/admin/goods/edit/" + id;
}

/**
 * 上架
 */
function putUpGoods() {
    var ids = getSelectedRows();
    if (ids == null) {
        return;
    }
    Swal.fire({
        title: "确认弹框",
        text: "确认要执行上架操作吗?",
        icon: "warning",iconColor:"#dea32c",
        showCancelButton: true,
        confirmButtonText: '确认',
        cancelButtonText: '取消'
    }).then((flag) => {
            if (flag.value) {
                $.ajax({
                    type: "PUT",
                    url: "/admin/goods/status/0",
                    contentType: "application/json",
                    data: JSON.stringify(ids),
                    success: function (r) {
                        if (r.resultCode == 200) {
                            Swal.fire({
                                text: "上架成功",
                                icon: "success",iconColor:"#1d953f",
                            });
                            $("#jqGrid").trigger("reloadGrid");
                        } else {
                            Swal.fire({
                                text: r.message,
                                icon: "error",iconColor:"#f05b72",
                            });
                        }
                    }
                });
            }
        }
    )
    ;
}

/**
 * 下架
 */
function putDownGoods() {
    var ids = getSelectedRows();
    if (ids == null) {
        return;
    }
    Swal.fire({
        title: "确认弹框",
        text: "确认要执行下架操作吗?",
        icon: "warning",iconColor:"#dea32c",
        showCancelButton: true,
        confirmButtonText: '确认',
        cancelButtonText: '取消'
    }).then((flag) => {
            if (flag.value) {
                $.ajax({
                    type: "PUT",
                    url: "/admin/goods/status/1",
                    contentType: "application/json",
                    data: JSON.stringify(ids),
                    success: function (r) {
                        if (r.resultCode == 200) {
                            Swal.fire({
                                text: "下架成功",
                                icon: "success",iconColor:"#1d953f",
                            });
                            $("#jqGrid").trigger("reloadGrid");
                        } else {
                            Swal.fire({
                                text: r.message,
                                icon: "error",iconColor:"#f05b72",
                            });
                        }
                    }
                });
            }
        }
    )
    ;
}