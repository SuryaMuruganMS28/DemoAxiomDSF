package com.example.studentapi.business.service;

import com.example.studentapi.business.dto.CreateWorkspaceRequest;
import com.example.studentapi.business.port.in.WorkspaceUseCase;
import com.example.studentapi.persistence.port.out.WorkspacePersistencePort;
import com.example.studentapi.persistence.entity.Workspace;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class WorkspaceService implements WorkspaceUseCase {

    @Autowired
    private WorkspacePersistencePort workspacePort;

    @Autowired
    private FileStorageService fileStorageService;

    @Override
    public Workspace createWorkspace(CreateWorkspaceRequest request) {

        Workspace workspace = new Workspace();
        workspace.setProjectName(request.getProjectName());
        workspace.setDescription(request.getDescription());
        workspace.setTechStack(request.getTechStack());
        workspace.setLocation(request.getLocation());
        workspace.setStatus(request.isStatus());

        workspace = workspacePort.save(workspace);

        try {
            fileStorageService.createWorkspaceStructure(workspace);
        } catch (Exception e) {
            e.printStackTrace();
        }

        return workspace;
    }
}
