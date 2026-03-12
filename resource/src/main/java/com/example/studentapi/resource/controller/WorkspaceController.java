package com.example.studentapi.resource.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

import com.example.studentapi.business.dto.CreateWorkspaceRequest;
import com.example.studentapi.business.port.in.WorkspaceUseCase;
import com.example.studentapi.persistence.entity.Workspace;

@RestController
@RequestMapping("/workspace")
public class WorkspaceController {

    @Autowired
    private WorkspaceUseCase workspaceUseCase;

    @PostMapping("/create")
    public ResponseEntity<Workspace> createWorkspace(
            @Valid @RequestBody CreateWorkspaceRequest request) {

        Workspace workspace = workspaceUseCase.createWorkspace(request);

        return ResponseEntity.status(201).body(workspace);
    }
}
