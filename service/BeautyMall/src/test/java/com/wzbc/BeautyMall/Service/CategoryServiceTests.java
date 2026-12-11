package com.wzbc.BeautyMall.Service;

import com.wzbc.BeautyMall.Exception.BusinessException;
import com.wzbc.BeautyMall.Mapper.CategoryMapper;
import com.wzbc.BeautyMall.Service.impl.CategoryServiceImpl;
import com.wzbc.BeautyMall.entity.DTO.CategoryDTO.CategorySaveDTO;
import com.wzbc.BeautyMall.entity.PO.CategoryPO;
import com.wzbc.BeautyMall.entity.VO.Category.CategoryTreeVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.util.ReflectionTestUtils;
import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class CategoryServiceTests {
    @Autowired
    private CategoryService service;

    private final AtomicInteger writes = new AtomicInteger();
    private CategoryPO category(Long id, Long parentId) {
        CategoryPO c = new CategoryPO(); c.setId(id); c.setParentId(parentId); return c;
    }
    private CategoryService service() {
        List<CategoryPO> rows = List.of(category(1L, 0L), category(2L, 1L));
        CategoryMapper mapper = (CategoryMapper) Proxy.newProxyInstance(CategoryMapper.class.getClassLoader(),
                new Class<?>[]{CategoryMapper.class}, (proxy, method, args) -> {
                    if (method.getName().equals("selectAllForUpdate")) return rows;
                    if (method.getName().equals("selectById")) return rows.stream().filter(c -> c.getId().equals(args[0])).findFirst().orElse(null);
                    if (method.getName().equals("insert")) ((CategoryPO) args[0]).setId(3L);
                    writes.incrementAndGet(); return 1;
                });
        CategoryServiceImpl service = new CategoryServiceImpl();
        ReflectionTestUtils.setField(service, "categoryMapper", mapper); return service;
    }
    private CategorySaveDTO dto(long parent) {
        CategorySaveDTO dto = new CategorySaveDTO(); dto.setParentId(parent); dto.setCategoryName("洁面"); return dto;
    }
    @Test void createsChildAndDeletesLeaf() {
        assertEquals(3L, service().createCategory(dto(1)));
        service().deleteCategory(2L); assertEquals(2, writes.get());
    }
    @Test void rejectsCyclesAndMissingParents() {
        assertThrows(BusinessException.class, () -> service().updateCategory(1L, dto(2)));
        assertThrows(BusinessException.class, () -> service().updateCategory(1L, dto(1)));
        assertThrows(BusinessException.class, () -> service().createCategory(dto(99)));
        assertEquals(0, writes.get());
    }
    @Test void rejectsParentDeletionAndMissingCategory() {
        assertThrows(BusinessException.class, () -> service().deleteCategory(1L));
        assertThrows(BusinessException.class, () -> service().getCategory(99L));
        assertEquals(0, writes.get());
    }
    @Test void rejectsInvalidInput() {
        CategorySaveDTO dto = dto(0); dto.setCategoryName(" ");
        assertThrows(BusinessException.class, () -> service().createCategory(dto));
        assertThrows(BusinessException.class, () -> service().listCategories(-1L, null));
        assertThrows(BusinessException.class, () -> service().listCategories(null, 2));
    }
}
