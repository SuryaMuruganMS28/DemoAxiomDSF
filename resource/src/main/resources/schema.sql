DROP TABLE IF EXISTS agent_state_transition;
DROP TABLE IF EXISTS event;
DROP TABLE IF EXISTS workflow;
DROP TABLE IF EXISTS requirement;
DROP TABLE IF EXISTS user_story;
DROP TABLE IF EXISTS workspace;

CREATE TABLE workspace (
    id INTEGER PRIMARY KEY,
    project_name VARCHAR(255),
    description VARCHAR(255),
    tech_stack VARCHAR(255),
    location VARCHAR(255),
    status BOOLEAN NOT NULL DEFAULT 1
);

CREATE TABLE requirement (
    id INTEGER PRIMARY KEY,
    workspace_id BIGINT,
    user_story_id BIGINT,
    requirement_text VARCHAR(255),
    created_at TIMESTAMP
);

CREATE TABLE user_story (
    id INTEGER PRIMARY KEY,
    requirement_id BIGINT,
    user_story_text VARCHAR(255)
);

CREATE TABLE workflow (
    id INTEGER PRIMARY KEY,
    workspace_id BIGINT,
    requirement_id BIGINT,
    user_story_id BIGINT,
    agent_name VARCHAR(255),
    state VARCHAR(255),
    sequence_number INTEGER NOT NULL DEFAULT 0,
    input_file_path VARCHAR(255),
    output_file_path VARCHAR(255),
    completion_status BOOLEAN NOT NULL DEFAULT 0,
    created_at TIMESTAMP
);

CREATE TABLE event (
    id INTEGER PRIMARY KEY,
    workspace_id BIGINT,
    requirement_id BIGINT,
    user_story_id BIGINT,
    agent_name VARCHAR(255),
    state VARCHAR(255),
    input_file_location VARCHAR(255),
    created_at TIMESTAMP
);

CREATE TABLE agent_state_transition (
    id INTEGER PRIMARY KEY,
    workspace_id BIGINT,
    workflow_id BIGINT,
    requirement_id BIGINT,
    user_story_id BIGINT,
    agent_name VARCHAR(255),
    previous_state VARCHAR(255),
    present_state VARCHAR(255),
    updated_at TIMESTAMP
);
