package com.app.agriven.service.impl;

import com.app.agriven.dto.response.CategoryResponse;
import com.app.agriven.repository.CategoryRepository;
import com.app.agriven.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;

    @Override
    public List<CategoryResponse> getAllCategories() {
        return categoryRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))
                .stream()
                .map(CategoryResponse::from)
                .toList();
    }
}
