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
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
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
    @Cacheable("categories")
    @Transactional(readOnly = true)
    public List<CategoryResponse> getAllCategories() {
        return categoryRepository.findByActiveTrueOrderByCategoryNameAsc().stream()
                .map(categoryMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryResponse> getAllCategoriesForAdmin() {
        return categoryRepository.findAllByOrderByCategoryNameAsc().stream()
                .map(categoryMapper::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryResponse getCategoryById(Integer categoryId) {
        Category category = findCategory(categoryId);
        if (!category.isActive()) throw new ResourceNotFoundException("Category not found");
        return categoryMapper.toResponse(category);
    }

    @Override
    @CacheEvict(value = "categories", allEntries = true)
    @Transactional
    public CategoryResponse createCategory(Integer actorUserId, CategoryRequest request) {
        String normalizedName = request.categoryName().trim();
        if (categoryRepository.existsByCategoryNameIgnoreCase(normalizedName)) {
            throw new ConflictException("Category name already exists");
        }

        Category category = new Category();
        category.setCategoryName(normalizedName);
        category.setDescription(InputNormalizer.blankToNull(request.description()));
        category.setActive(request.active() == null || request.active());
        Category saved = categoryRepository.save(category);

        if (actorUserId != null) {
            auditLogService.recordTargetByIds(actorUserId, "CREATE_CATEGORY", "CATEGORY",
                    saved.getCategoryId().toString(), "Created category " + saved.getCategoryName());
        }

        return categoryMapper.toResponse(saved);
    }

    @Override
    @CacheEvict(value = "categories", allEntries = true)
    @Transactional
    public CategoryResponse updateCategory(Integer actorUserId, Integer categoryId, CategoryRequest request) {
        Category category = findCategory(categoryId);
        String normalizedName = request.categoryName().trim();
        if (categoryRepository.existsByCategoryNameIgnoreCaseAndCategoryIdNot(normalizedName, categoryId)) {
            throw new ConflictException("Category name already exists");
        }

        category.setCategoryName(normalizedName);
        category.setDescription(InputNormalizer.blankToNull(request.description()));
        if (request.active() != null) category.setActive(request.active());
        Category saved = categoryRepository.save(category);

        if (actorUserId != null) {
            auditLogService.recordTargetByIds(actorUserId, "UPDATE_CATEGORY", "CATEGORY",
                    saved.getCategoryId().toString(), "Updated category " + saved.getCategoryName());
        }

        return categoryMapper.toResponse(saved);
    }

    @Override
    @CacheEvict(value = "categories", allEntries = true)
    @Transactional
    public void deleteCategory(Integer actorUserId, Integer categoryId) {
        Category category = findCategory(categoryId);
        updateCategoryStatus(actorUserId, categoryId, false);
    }

    @Override
    @CacheEvict(value = "categories", allEntries = true)
    @Transactional
    public CategoryResponse updateCategoryStatus(Integer actorUserId, Integer categoryId, boolean active) {
        Category category = findCategory(categoryId);
        category.setActive(active);
        Category saved = categoryRepository.save(category);
        if (actorUserId != null) {
            auditLogService.recordTargetByIds(actorUserId, "UPDATE_CATEGORY_STATUS", "CATEGORY",
                    categoryId.toString(), "Set category " + categoryId + " active=" + active);
        }
        return categoryMapper.toResponse(saved);
    }

    private Category findCategory(Integer categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
    }
}
