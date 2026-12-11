package com.campusfind.category;

import com.campusfind.audit.service.AuditLogService;
import com.campusfind.category.dto.CategoryMapper;
import com.campusfind.category.dto.CategoryRequest;
import com.campusfind.category.dto.CategoryResponse;
import com.campusfind.category.entity.Category;
import com.campusfind.category.repository.CategoryRepository;
import com.campusfind.category.service.CategoryServiceImpl;
import com.campusfind.common.exception.ConflictException;
import com.campusfind.common.exception.ResourceNotFoundException;
import com.campusfind.item.repository.ItemReportRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private ItemReportRepository itemReportRepository;
    @Mock
    private AuditLogService auditLogService;

    private CategoryServiceImpl categoryService;

    @BeforeEach
    void setUp() {
        categoryService = new CategoryServiceImpl(
                categoryRepository,
                itemReportRepository,
                new CategoryMapper(),
                auditLogService
        );
    }

    @Test
    void getAllCategoriesReturnsOrderedResponses() {
        Category electronics = category(1, "Electronics", "Devices");
        Category keys = category(2, "Keys", "Key rings");
        when(categoryRepository.findAllByOrderByCategoryNameAsc()).thenReturn(List.of(electronics, keys));

        List<CategoryResponse> responses = categoryService.getAllCategories();

        assertEquals(2, responses.size());
        assertEquals("Electronics", responses.get(0).categoryName());
        assertEquals("Keys", responses.get(1).categoryName());
    }

    @Test
    void createCategoryNormalizesAndRecordsAudit() {
        when(categoryRepository.existsByCategoryNameIgnoreCase("Electronics")).thenReturn(false);
        when(categoryRepository.save(any(Category.class))).thenAnswer(invocation -> {
            Category saved = invocation.getArgument(0);
            saved.setCategoryId(10);
            return saved;
        });

        CategoryResponse response = categoryService.createCategory(
                1,
                new CategoryRequest("  Electronics  ", "   ")
        );

        assertEquals(10, response.categoryId());
        assertEquals("Electronics", response.categoryName());
        assertEquals(null, response.description());
        verify(auditLogService).recordByIds(eq(1), eq("CREATE_CATEGORY"), isNull(), isNull(), contains("Electronics"));
    }

    @Test
    void createCategoryRejectsDuplicateName() {
        when(categoryRepository.existsByCategoryNameIgnoreCase("Electronics")).thenReturn(true);

        assertThrows(ConflictException.class, () ->
                categoryService.createCategory(1, new CategoryRequest("Electronics", "Phones")));
    }

    @Test
    void updateCategoryUpdatesFieldsAndRecordsAudit() {
        Category existing = category(3, "Bags", "Backpacks");
        when(categoryRepository.findById(3)).thenReturn(Optional.of(existing));
        when(categoryRepository.existsByCategoryNameIgnoreCaseAndCategoryIdNot("Luggage", 3)).thenReturn(false);
        when(categoryRepository.save(existing)).thenReturn(existing);

        CategoryResponse response = categoryService.updateCategory(
                2,
                3,
                new CategoryRequest("Luggage", "Bags and suitcases")
        );

        assertEquals("Luggage", response.categoryName());
        assertEquals("Bags and suitcases", response.description());
        verify(auditLogService).recordByIds(eq(2), eq("UPDATE_CATEGORY"), isNull(), isNull(), contains("Luggage"));
    }

    @Test
    void deleteCategoryBlocksWhenReferencedByItems() {
        Category existing = category(4, "Documents", "ID cards");
        when(categoryRepository.findById(4)).thenReturn(Optional.of(existing));
        when(itemReportRepository.existsByCategoryCategoryId(4)).thenReturn(true);

        assertThrows(ConflictException.class, () -> categoryService.deleteCategory(1, 4));
    }

    @Test
    void deleteCategoryDeletesUnusedCategory() {
        Category existing = category(5, "Other", "Misc");
        when(categoryRepository.findById(5)).thenReturn(Optional.of(existing));
        when(itemReportRepository.existsByCategoryCategoryId(5)).thenReturn(false);

        categoryService.deleteCategory(1, 5);

        verify(categoryRepository).delete(existing);
        verify(auditLogService).recordByIds(eq(1), eq("DELETE_CATEGORY"), isNull(), isNull(), contains("Other"));
    }

    @Test
    void getCategoryByIdThrowsWhenMissing() {
        when(categoryRepository.findById(99)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> categoryService.getCategoryById(99));
    }

    private Category category(Integer id, String name, String description) {
        Category category = new Category();
        category.setCategoryId(id);
        category.setCategoryName(name);
        category.setDescription(description);
        return category;
    }
}
