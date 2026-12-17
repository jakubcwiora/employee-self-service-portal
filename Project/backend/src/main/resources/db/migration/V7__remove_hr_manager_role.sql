UPDATE user_roles
SET role = 'DEPARTMENT_MANAGER'
WHERE role = 'HR_MANAGER'
  AND NOT EXISTS (
      SELECT 1
      FROM user_roles existing
      WHERE existing.user_id = user_roles.user_id
        AND existing.role = 'DEPARTMENT_MANAGER'
  );

DELETE FROM user_roles
WHERE role = 'HR_MANAGER';

ALTER TABLE user_roles
    DROP CONSTRAINT chk_user_roles_val;

ALTER TABLE user_roles
    ADD CONSTRAINT chk_user_roles_val CHECK (role IN (
        'EMPLOYEE',
        'DEPARTMENT_MANAGER',
        'HR',
        'BOARD',
        'CEO',
        'ADMIN'
    ));
