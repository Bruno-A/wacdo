-- The uniqueness of the email of a collaborator is a rule of the application, not of the
-- schema: it only applies to the collaborators that are not soft deleted, so that an email
-- carried by a deleted collaborator can be given to a new one.
--
-- The constraint is dropped, because it would refuse the duplicate rows the application
-- already refuses with a readable message under the field.
ALTER TABLE employee DROP CONSTRAINT uk_employee_email;
