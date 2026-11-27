package com.liyf.shop.product.service.impl;

import com.liyf.shop.product.entity.ProductCategory;
import com.liyf.shop.product.vo.CategoryVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** 分类树组装纯逻辑测试（不碰库）。 */
class CategoryServiceImplTest {

    private ProductCategory cat(long id, long parentId, String name) {
        ProductCategory c = new ProductCategory();
        c.setId(id);
        c.setParentId(parentId);
        c.setName(name);
        c.setLevel(parentId == 0 ? 1 : 2);
        c.setSort(0);
        return c;
    }

    @Test
    @DisplayName("扁平列表组装成两级树")
    void buildsTwoLevelTree() {
        List<CategoryVO> roots = CategoryServiceImpl.buildTree(List.of(
                cat(1, 0, "数码"), cat(2, 0, "服饰"),
                cat(101, 1, "手机"), cat(102, 1, "电脑"), cat(201, 2, "男装")));

        assertThat(roots).hasSize(2);
        assertThat(roots.get(0).getName()).isEqualTo("数码");
        assertThat(roots.get(0).getChildren()).extracting(CategoryVO::getName)
                .containsExactly("手机", "电脑");
        assertThat(roots.get(1).getName()).isEqualTo("服饰");
        assertThat(roots.get(1).getChildren()).extracting(CategoryVO::getName)
                .containsExactly("男装");
    }
}