package com.lifelab.create.service;

import com.lifelab.common.exception.BusinessRuleException;
import com.lifelab.common.exception.ResourceNotFoundException;
import com.lifelab.create.dto.MaterialRequest;
import com.lifelab.create.dto.MaterialResponse;
import com.lifelab.create.entity.ProjectMaterial;
import com.lifelab.create.mapper.CreateMapper;
import com.lifelab.create.repository.ProjectMaterialRepository;
import com.lifelab.create.repository.ProjectRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Materials and tools of a project. The project's owner is checked on every call. */
@Service
public class ProjectMaterialService {

    static final int MAX_MATERIALS = 200;

    private final ProjectMaterialRepository materials;
    private final ProjectRepository projects;
    private final CreateMapper mapper;

    public ProjectMaterialService(ProjectMaterialRepository materials, ProjectRepository projects, CreateMapper mapper) {
        this.materials = materials;
        this.projects = projects;
        this.mapper = mapper;
    }

    @Transactional
    public MaterialResponse create(UUID ownerId, UUID projectId, MaterialRequest r) {
        requireProject(ownerId, projectId);
        if (materials.countByProjectId(projectId) >= MAX_MATERIALS) {
            throw new BusinessRuleException("A project can have at most " + MAX_MATERIALS + " materials and tools");
        }
        ProjectMaterial m = new ProjectMaterial(projectId, ownerId, r.kind(), clean(r.name()).strip());
        fill(m, r);
        return mapper.toResponse(materials.saveAndFlush(m));
    }

    @Transactional
    public MaterialResponse update(UUID ownerId, UUID projectId, UUID id, MaterialRequest r) {
        requireProject(ownerId, projectId);
        ProjectMaterial m = materials.findByIdAndProjectIdAndOwnerId(id, projectId, ownerId)
                .orElseThrow(() -> ResourceNotFoundException.of("Material"));
        m.setKind(r.kind());
        m.setName(clean(r.name()).strip());
        fill(m, r);
        return mapper.toResponse(materials.saveAndFlush(m));
    }

    @Transactional
    public void delete(UUID ownerId, UUID projectId, UUID id) {
        requireProject(ownerId, projectId);
        ProjectMaterial m = materials.findByIdAndProjectIdAndOwnerId(id, projectId, ownerId)
                .orElseThrow(() -> ResourceNotFoundException.of("Material"));
        materials.delete(m);
    }

    private void fill(ProjectMaterial m, MaterialRequest r) {
        String quantity = clean(r.quantity()).strip();
        m.setQuantity(quantity.isEmpty() ? null : quantity);
        m.setCost(r.cost());
        if (r.acquired() != null) {
            m.setAcquired(r.acquired());
        }
    }

    private void requireProject(UUID ownerId, UUID projectId) {
        if (projects.findByIdAndOwnerId(projectId, ownerId).isEmpty()) {
            throw ResourceNotFoundException.of("Project");
        }
    }

    private static String clean(String s) {
        return s == null ? "" : s.replace("\u0000", "");
    }
}
