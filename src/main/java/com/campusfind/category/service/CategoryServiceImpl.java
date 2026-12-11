package com.campusfind.category.service;

import com.campusfind.audit.service.AuditLogService;
import com.campusfind.category.dto.CategoryMapper;
import com.campusfind.category.dto.CategoryRequest;
import com.campusfind.category.dto.CategoryResponse;
import com.campusfind.category.entity.Category;
import com.campusfind.category.repository.CategoryRepository;
import com.campusfind.common.exception.ConflictException;
import com.campusfind.common.exception.ResourceNotFoundException;
import com.campusfind.common.validation.InputNormalizer;
import com.campusfind.item.repository.ItemReportRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoryServiceImpl implements CategoryService {
    private final CategoryRepository categoryRepository;
    private final ItemReportRepository itemReportRepository;
    private final CategoryMapper categoryMapper;
    private final AuditLogService auditLogService;

    public CategoryServiceImpl(CategoryRepository categoryRepository,
                               ItemReportRepository itemReportRepository,
                               CategoryMapper categoryMapper,
                               AuditLogService auditLogService) {
        this.categoryRepository = categoryRepository;
        this.itemReportRepository = itemReportRepository;
        this.categoryMapper = categoryMapper;
        this.auditLogService = auditLogService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> getAllCategories() {
        return categoryRepository.findAllByOrderByCategoryNameAsc().stream()
                .map(categoryMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryResponse getCategoryById(Integer categoryId) {
        return categoryMapper.toResponse(findCategory(categoryId));
    }

    @Override
    @Transactional
    public CategoryResponse createCategory(Integer actorUserId, CategoryRequest request) {
        String normalizedName = request.categoryName().trim();
        if (categoryRepository.existsByCategoryNameIgnoreCase(normalizedName)) {
            throw new ConflictException("Category name already exists");
        }

        Category category = new Category();
        category.setCategoryName(normalizedName);
        category.setDescription(InputNormalizer.blankToNull(request.description()));
        Category saved = categoryRepository.save(category);

        if (actorUserId != null) {
            auditLogService.recordByIds(
                    actorUserId,
                    "CREATE_CATEGORY",
                    null,
                    null,
                    "Created category " + saved.getCategoryId() + " (" + saved.getCategoryName() + ")"
            );
        }

        return categoryMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public CategoryResponse updateCategory(Integer actorUserId, Integer categoryId, CategoryRequest request) {
        Category category = findCategory(categoryId);
        String normalizedName = request.categoryName().trim();
        if (categoryRepository.existsByCategoryNameIgnoreCaseAndCategoryIdNot(normalizedName, categoryId)) {
            throw new ConflictException("Category name already exists");
        }

        category.setCategoryName(normalizedName);
        category.setDescription(InputNormalizer.blankToNull(request.description()));
        Category saved = categoryRepository.save(category);

        if (actorUserId != null) {
            auditLogService.recordByIds(
                    actorUserId,
                    "UPDATE_CATEGORY",
                    null,
                    null,
                    "Updated category " + saved.getCategoryId() + " (" + saved.getCategoryName() + ")"
            );
        }

        return categoryMapper.toResponse(saved);
    }

    @Override
    @Transactional
    public void deleteCategory(Integer actorUserId, Integer categoryId) {
        Category category = findCategory(categoryId);
        if (itemReportRepository.existsByCategoryCategoryId(categoryId)) {
            throw new ConflictException("Cannot delete category while item reports reference it");
        }

        categoryRepository.delete(category);

        if (actorUserId != null) {
            auditLogService.recordByIds(
                    actorUserId,
                    "DELETE_CATEGORY",
                    null,
                    null,
                    "Deleted category " + category.getCategoryId() + " (" + category.getCategoryName() + ")"
            );
        }
    }

    private Category findCategory(Integer categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
    }
}
