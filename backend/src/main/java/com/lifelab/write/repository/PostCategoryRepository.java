package com.lifelab.write.repository;

import com.lifelab.write.entity.PostCategory;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostCategoryRepository extends JpaRepository<PostCategory, Short> {

    List<PostCategory> findAllByOrderBySortOrder();
}
