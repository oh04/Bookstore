# Individual Contribution Summary

Each member should submit this contribution summary with their own report, source code, SQL files, Git history, presentation, and required video link. The responsibilities below summarize the work completed during the project without listing every individual revision.

## Omar Hasan

**Primary areas:** project foundation, sample data, authentication, and catalog search.

- Created the initial repository structure and Java/Maven project foundation.
- Prepared the original sample data used to test the tables and customer workflows.
- Built the original Login page and Browse Books page using JDBC, including customer ID tracking for later orders and reviews.
- Contributed to the early Dashboard/navigation layout and the initial page placeholders for Orders, Reviews, and Administration.
- Helped organize the early `create_schema.sql` and query setup used while connecting the Java application to MySQL; the final schema and query set were later completed and documented by the team.
- Added hashed demo passwords and helped make the database connection work with each member’s local MySQL credentials.

## Pranavi Immanni

**Primary areas:** database design, application functionality, and user interface.

- Completed the final ER diagram and relational schema for the six main tables, including their relationships, keys, and constraints.
- Wrote and tested the main SQL queries for catalog searches, order history, reviews, and administration.
- Implemented the Orders, Reviews, and Administration pages, including order history, review workflows, book management, and order-status updates.
- Implemented profile editing, logout, and the shared customer/admin navigation behavior.
- Developed the SJ Library interface, including the dashboard, reusable rounded components, themed dialogs, navigation, and bookworm branding.

## Vishalkiran Raichur

**Primary areas:** database setup, expanded catalog data, and database documentation.

- Created and maintained the MySQL table definitions, keys, relationships, and integrity constraints.
- Added the `Role` and `OrderStatus` fields and prepared the upgrade script needed for existing databases.
- Added the expanded catalog containing approximately 1,000 books and authors so the application could be tested with a larger dataset.
- Contributed the initial Administrator page and its database-related requirements for roles and order statuses.
- Documented the database design, including relationships, keys, constraints, and BCNF relations, along with account, order, review, and administration queries.

## Shared team work

All three members contributed to combining the branches, checking the customer and administrator workflows, preparing the final report and presentation, testing the database operations, and organizing the demonstration.

For Git authors that use a username instead of a full name, the individual submission should identify the matching team member. Git history and development checkpoints are documented separately in [CHECKPOINTS.md](CHECKPOINTS.md).
