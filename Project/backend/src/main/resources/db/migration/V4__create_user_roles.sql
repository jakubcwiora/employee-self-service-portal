CREATE TABLE user_roles
(
    user_id BIGINT      NOT NULL,
    role    VARCHAR(50) NOT NULL,

    CONSTRAINT pk_user_roles PRIMARY KEY (user_id, role),
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES app_users (id) ON DELETE CASCADE,
    CONSTRAINT chk_user_roles_val CHECK (role IN (
                                                  'EMPLOYEE',
                                                  'DEPARTMENT_MANAGER',
                                                  'HR',
                                                  'HR_MANAGER',
                                                  'BOARD',
                                                  'CEO',
                                                  'ADMIN'
        ))
);