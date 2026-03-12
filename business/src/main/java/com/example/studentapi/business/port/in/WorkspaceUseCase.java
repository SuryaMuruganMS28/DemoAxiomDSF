package com.example.studentapi.business.port.in;

import com.example.studentapi.business.dto.CreateWorkspaceRequest;
import com.example.studentapi.persistence.entity.Workspace;

public interface WorkspaceUseCase {
    Workspace createWorkspace(CreateWorkspaceRequest request);
}
