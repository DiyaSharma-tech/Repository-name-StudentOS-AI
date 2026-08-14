USE studentos_ai;

-- =====================================================================
-- Deterministic test seed (Parts 1-4)
--   Student A (a@student.com)          id=1 - full profile + classroom progress
--   Student B (b@student.com)          id=2 - partial profile + partial classroom progress
--   Student C (c@student.com)          id=3 - no profile, no progress (empty-state tests)
--   Operator  (operator@studentos.com) id=4 - ADMIN
-- Passwords: Password@123 for students, Admin@123 for the admin.
-- Classroom XP rules (single XP system): EASY=10, MEDIUM=20, HARD=30.
-- =====================================================================

SET FOREIGN_KEY_CHECKS = 0;
TRUNCATE TABLE activities;
TRUNCATE TABLE user_achievements;
TRUNCATE TABLE achievements;
TRUNCATE TABLE placement_notifications;
TRUNCATE TABLE placement_offers;
TRUNCATE TABLE placement_interview_rounds;
TRUNCATE TABLE application_status_history;
TRUNCATE TABLE placement_applications;
TRUNCATE TABLE student_target_companies;
TRUNCATE TABLE placement_drives;
TRUNCATE TABLE company_requirements;
TRUNCATE TABLE companies;
TRUNCATE TABLE placement_readiness;
TRUNCATE TABLE resumes;
TRUNCATE TABLE roadmap_milestones;
TRUNCATE TABLE roadmaps;
TRUNCATE TABLE xp_transactions;
TRUNCATE TABLE coding_submissions;
TRUNCATE TABLE coding_progress;
TRUNCATE TABLE topic_progress;
TRUNCATE TABLE learning_resources;
TRUNCATE TABLE topics;
TRUNCATE TABLE subjects;
TRUNCATE TABLE student_profiles;
TRUNCATE TABLE refresh_tokens;
TRUNCATE TABLE email_otps;
TRUNCATE TABLE phone_otps;
TRUNCATE TABLE users;
SET FOREIGN_KEY_CHECKS = 1;

-- ---------------------------------------------------------------------
-- Users
-- ---------------------------------------------------------------------
INSERT INTO users (id, name, email, phone, password_hash, email_verified, phone_verified, role, last_login_at) VALUES
  (1, 'Student A', 'a@student.com', '+919810000001', '$2a$10$ICXoLjmhfUtxHR4VefhslONdhWbXRPe1PtxzVTI08Nw7k.LzPd/H2', TRUE, TRUE, 'STUDENT', NOW() - INTERVAL 1 HOUR),
  (2, 'Student B', 'b@student.com', '+919810000002', '$2a$10$ICXoLjmhfUtxHR4VefhslONdhWbXRPe1PtxzVTI08Nw7k.LzPd/H2', TRUE, TRUE, 'STUDENT', NOW() - INTERVAL 2 HOUR),
  (3, 'Student C', 'c@student.com', '+919810000003', '$2a$10$ICXoLjmhfUtxHR4VefhslONdhWbXRPe1PtxzVTI08Nw7k.LzPd/H2', TRUE, TRUE, 'STUDENT', NULL),
  (4, 'Operator',  'operator@studentos.com', '+919810000099', '$2a$10$KD2pEgJ5KLoVeD9c18RIEuBs6JzG6nxJ9OUMqjxPQf8bgPWiY625G', TRUE, TRUE, 'ADMIN', NOW() - INTERVAL 1 DAY);

-- ---------------------------------------------------------------------
-- Student profiles (A and B only)
-- ---------------------------------------------------------------------
INSERT INTO student_profiles
  (id, user_id, college, department, branch, semester, section, skills, interests, favorite_subjects, weak_subjects, career_goal, dream_company, github_url, linkedin_url, cgpa, backlogs, graduation_year, years_of_experience)
VALUES
  (1, 1, 'Adamas University', 'Computer Science', 'CSE', 5, 'A',
   JSON_ARRAY('Java', 'Python', 'SQL'), JSON_ARRAY('AI', 'Web Development'),
   JSON_ARRAY('DBMS', 'Java'), JSON_ARRAY('Operating Systems'),
   'Software Developer', 'Google',
   'https://github.com/studenta', 'https://linkedin.com/in/studenta',
   8.10, 0, 2027, 0.0),
  (2, 2, 'Jadavpur University', 'Electronics', 'ECE', 6, 'B',
   JSON_ARRAY('C++', 'MATLAB'), JSON_ARRAY('Robotics', 'IoT'),
   JSON_ARRAY('Signal Processing', 'C++'), JSON_ARRAY('Data Structures'),
   'Embedded Systems Engineer', 'Texas Instruments',
   'https://github.com/studentb', 'https://linkedin.com/in/studentb',
   6.80, 1, 2026, 0.0);

-- ---------------------------------------------------------------------
-- Part 4: subject catalog (global, not per-user)
-- ---------------------------------------------------------------------
INSERT INTO subjects (id, name, code, description, short_description, icon, difficulty, active, display_order) VALUES
  (1, 'DBMS', 'DBMS', 'Database Management Systems', 'Design and query relational databases', '🗄️', 'MEDIUM', TRUE, 1),
  (2, 'Java', 'JAVA', 'Java Programming', 'Core Java from syntax to modern streams', '☕', 'MEDIUM', TRUE, 2),
  (3, 'DSA', 'DSA', 'Data Structures and Algorithms', 'Essential data structures and algorithm design', '🧩', 'HARD', TRUE, 3);

-- ---------------------------------------------------------------------
-- Part 4: topics (28) -- DBMS 1-10, Java 11-20, DSA 21-28
-- ---------------------------------------------------------------------
INSERT INTO topics (id, subject_id, title, description, content, difficulty, estimated_minutes, display_order) VALUES
  (1, 1, 'Introduction', 'What a DBMS is and why we need one.',
   '<p>A <strong>Database Management System (DBMS)</strong> is software that lets you store, retrieve, and manage data efficiently while keeping it secure, consistent, and available to many users at once.</p><p>In this topic you will learn why databases replaced file systems, what the core components of a DBMS are, and where a DBMS sits in a modern application stack.</p><h3>Important concepts</h3><ul><li>Data vs information</li><li>DBMS vs file system</li><li>ACID properties (overview)</li></ul>',
   'EASY', 20, 1),
  (2, 1, 'Database Architecture', 'The layered structure of a database system.',
   '<p>A database system is built in layers: the storage engine, the query processor, and the user-facing interfaces. The <strong>three-schema architecture</strong> separates the external view (what users see), the conceptual view (the logical model), and the internal view (physical storage).</p><p>Most modern DBMS deployments follow a client-server model, and web applications usually add a separate application server between the client and the database.</p><h3>Important concepts</h3><ul><li>Three-schema architecture</li><li>Client-server model</li><li>Physical vs logical independence</li></ul>',
   'EASY', 25, 2),
  (3, 1, 'ER Model', 'Modeling the real world with entities and relationships.',
   '<p>The <strong>Entity-Relationship (ER) model</strong> describes data as entities (things), attributes (properties), and relationships (connections). It is the standard design step before implementing a schema.</p><p>Cardinality describes how many of one entity relate to another: one-to-one, one-to-many, and many-to-many. Many-to-many relationships are implemented with junction tables.</p><h3>Important concepts</h3><ul><li>Entity, attribute, relationship</li><li>Cardinality and participation</li><li>Primary keys from the ER diagram</li></ul>',
   'MEDIUM', 30, 3),
  (4, 1, 'Relational Model', 'Tables, tuples, and integrity constraints.',
   '<p>The <strong>relational model</strong> represents data as relations (tables) with rows (tuples) and named columns (attributes). Every table has a primary key that uniquely identifies each row.</p><p>Integrity constraints - entity, referential, and domain - keep the data consistent, and foreign keys link tables together.</p><h3>Important concepts</h3><ul><li>Relation, tuple, attribute, degree</li><li>Primary key and foreign key</li><li>Referential integrity</li></ul>',
   'MEDIUM', 30, 4),
  (5, 1, 'Keys', 'Super, candidate, primary, and foreign keys.',
   '<p>A <strong>key</strong> is a set of attributes used to identify or reference rows. A super key identifies rows; a candidate key is a minimal super key; one candidate key is chosen as the primary key.</p><p>Foreign keys enforce referential integrity by pointing from one table to the primary key of another.</p><h3>Important concepts</h3><ul><li>Super key vs candidate key</li><li>Primary key vs foreign key</li><li>Composite keys</li></ul>',
   'MEDIUM', 25, 5),
  (6, 1, 'Normalization', 'Removing redundancy through normal forms.',
   '<p><strong>Normalization</strong> organizes a schema to reduce redundancy and avoid update anomalies. Functional dependencies tell us which attributes determine others.</p><p>First normal form (1NF) removes repeating groups, 2NF removes partial dependencies, 3NF removes transitive dependencies, and BCNF tightens 3NF further.</p><h3>Important concepts</h3><ul><li>Functional dependencies</li><li>1NF, 2NF, 3NF, BCNF</li><li>Decomposition and lossless joins</li></ul>',
   'MEDIUM', 45, 6),
  (7, 1, 'SQL', 'The query language for relational databases.',
   '<p><strong>SQL (Structured Query Language)</strong> is how we talk to a relational database. The core statements are SELECT, INSERT, UPDATE, and DELETE.</p><p>Queries combine filtering (WHERE), sorting (ORDER BY), grouping (GROUP BY), and aggregation (COUNT, SUM, AVG, MIN, MAX).</p><h3>Important concepts</h3><ul><li>DDL vs DML</li><li>SELECT, WHERE, ORDER BY, GROUP BY</li><li>Aggregate functions and aliases</li></ul>',
   'EASY', 40, 7),
  (8, 1, 'Joins', 'Combining data from multiple tables.',
   '<p>A <strong>join</strong> combines rows from two or more tables based on a related column. INNER JOIN keeps only matching rows; LEFT and RIGHT JOIN keep unmatched rows from one side; FULL JOIN keeps all rows.</p><p>Join conditions usually compare primary and foreign keys, and indexes on those columns make joins fast.</p><h3>Important concepts</h3><ul><li>INNER, LEFT, RIGHT, FULL joins</li><li>ON vs WHERE placement</li><li>Self-joins</li></ul>',
   'MEDIUM', 35, 8),
  (9, 1, 'Transactions', 'Atomicity, consistency, isolation, durability.',
   '<p>A <strong>transaction</strong> is a sequence of operations treated as one unit. The ACID properties guarantee that transactions are atomic, leave the database consistent, are isolated from each other, and survive crashes.</p><p>COMMIT makes changes permanent; ROLLBACK undoes them. Isolation levels trade consistency against concurrency.</p><h3>Important concepts</h3><ul><li>ACID properties</li><li>COMMIT and ROLLBACK</li><li>Isolation levels</li></ul>',
   'MEDIUM', 30, 9),
  (10, 1, 'Indexing', 'Speeding up lookups with index structures.',
   '<p>An <strong>index</strong> is a data structure (usually a B-tree or hash table) that lets the database find rows without scanning the whole table.</p><p>Clustered indexes store rows in key order; non-clustered indexes store a pointer to the row. Indexes speed up reads but add cost to writes and take space, so they must be chosen deliberately.</p><h3>Important concepts</h3><ul><li>B-tree vs hash indexes</li><li>Clustered vs non-clustered</li><li>Trade-offs: read speed vs write cost</li></ul>',
   'HARD', 35, 10),
  (11, 2, 'Introduction', 'The Java platform and your first program.',
   '<p>Java is a compiled, object-oriented language that runs on the <strong>JVM (Java Virtual Machine)</strong>, giving it the "write once, run anywhere" property. The JDK provides the compiler, libraries, and tools.</p><p>A minimal program defines a class with a main method; javac compiles it to bytecode and the JVM executes it.</p><h3>Important concepts</h3><ul><li>JVM, JDK, JRE</li><li>Bytecode and portability</li><li>Anatomy of a main method</li></ul>',
   'EASY', 15, 1),
  (12, 2, 'Variables', 'Primitives, references, and scope.',
   '<p><strong>Variables</strong> hold values; every variable has a type. Java has eight primitive types (int, long, double, boolean, char, ...) plus reference types that point to objects.</p><p>Local variables live in methods, instance fields belong to objects, and static fields belong to the class. Scope and shadowing matter for readability.</p><h3>Important concepts</h3><ul><li>Primitive vs reference types</li><li>Default values of fields</li><li>Variable scope</li></ul>',
   'EASY', 20, 2),
  (13, 2, 'Control Flow', 'Conditionals and loops.',
   '<p>Java programs make decisions with <strong>if/else</strong> and <strong>switch</strong>, and repeat work with <strong>for</strong>, <strong>while</strong>, and <strong>do-while</strong> loops.</p><p>break exits a loop early and continue skips to the next iteration. Choose the loop form that best expresses the iteration.</p><h3>Important concepts</h3><ul><li>if/else and switch</li><li>for vs while vs do-while</li><li>break and continue</li></ul>',
   'EASY', 30, 3),
  (14, 2, 'OOP', 'The four pillars of object-oriented programming.',
   '<p>Java is object-oriented: programs are organized around <strong>objects</strong> that bundle state and behavior. The four pillars are encapsulation, abstraction, inheritance, and polymorphism.</p><p>Encapsulation hides implementation behind methods; abstraction exposes only what callers need; inheritance and polymorphism let related classes share and override behavior.</p><h3>Important concepts</h3><ul><li>Encapsulation and abstraction</li><li>Inheritance and polymorphism</li><li>Composition over inheritance</li></ul>',
   'MEDIUM', 40, 4),
  (15, 2, 'Classes and Objects', 'Defining types and creating instances.',
   '<p>A <strong>class</strong> is a blueprint; an <strong>object</strong> is an instance of that blueprint. Constructors initialize new objects, and access modifiers (public, private, protected) control visibility.</p><p>The this keyword refers to the current object, and new allocates an instance on the heap.</p><h3>Important concepts</h3><ul><li>Class vs object</li><li>Constructors and overloading</li><li>Access modifiers</li></ul>',
   'MEDIUM', 35, 5),
  (16, 2, 'Inheritance', 'Reusing and extending behavior with extends.',
   '<p><strong>Inheritance</strong> lets a subclass extend a superclass with the extends keyword, inheriting fields and methods and overriding behavior where needed.</p><p>super calls the parent constructor or method. Every class ultimately inherits from java.lang.Object.</p><h3>Important concepts</h3><ul><li>extends and super</li><li>Method overriding vs overloading</li><li>The Object class and equals/hashCode</li></ul>',
   'MEDIUM', 30, 6),
  (17, 2, 'Polymorphism', 'Many forms: overloading, overriding, and interfaces.',
   '<p><strong>Polymorphism</strong> means "many forms". Compile-time polymorphism is method overloading; runtime polymorphism happens when a variable of a supertype or interface references a subtype, and the overridden method of the actual object runs.</p><p>Interfaces define contracts that any class can implement, enabling loose coupling.</p><h3>Important concepts</h3><ul><li>Overloading vs overriding</li><li>Upcasting and dynamic dispatch</li><li>Interfaces and default methods</li></ul>',
   'MEDIUM', 30, 7),
  (18, 2, 'Exception Handling', 'Fail gracefully with try/catch/finally.',
   '<p>Exceptions are objects describing failures. Checked exceptions must be declared or handled; unchecked exceptions (RuntimeException subclasses) do not.</p><p>try/catch/finally, the try-with-resources statement, and custom exception classes keep error handling explicit and cleanup reliable.</p><h3>Important concepts</h3><ul><li>Checked vs unchecked exceptions</li><li>try/catch/finally</li><li>try-with-resources</li></ul>',
   'MEDIUM', 35, 8),
  (19, 2, 'Collections', 'List, Set, and Map frameworks.',
   '<p>The <strong>Collections Framework</strong> provides reusable data containers: List (ordered, allows duplicates), Set (unique elements), and Map (key to value pairs).</p><p>ArrayList offers fast indexed access; LinkedList excels at insertion; HashMap gives O(1) average lookups; TreeSet/TreeMap keep sorted order.</p><h3>Important concepts</h3><ul><li>List, Set, Map interfaces</li><li>ArrayList vs LinkedList vs HashMap</li><li>Iteration and generics</li></ul>',
   'MEDIUM', 40, 9),
  (20, 2, 'Streams', 'Functional processing of collections.',
   '<p><strong>Streams</strong> process collections declaratively: filter, map, and reduce operations form a pipeline that runs lazily over the elements.</p><p>Lambdas and method references supply the behavior, and parallel streams can use multiple cores when the workload is suitable.</p><h3>Important concepts</h3><ul><li>filter, map, sorted, reduce</li><li>Lazy evaluation and terminal operations</li><li>parallel() streams</li></ul>',
   'HARD', 45, 10),
  (21, 3, 'Arrays', 'Contiguous storage with O(1) access.',
   '<p>An <strong>array</strong> stores elements of one type in contiguous memory, giving constant-time access by index. Inserting or removing in the middle costs O(n) because elements shift.</p><p>Arrays are the building block for more complex structures; knowing when to prefer them over linked structures is a core skill.</p><h3>Important concepts</h3><ul><li>Index-based access</li><li>Traversal and two-pointer patterns</li><li>Time complexity of operations</li></ul>',
   'EASY', 20, 1),
  (22, 3, 'Strings', 'Working with sequences of characters.',
   '<p>A <strong>string</strong> is an immutable sequence of characters. Immutability makes strings safe to share but means every change creates a new object, so StringBuilder is preferred for heavy concatenation.</p><p>Common patterns include palindrome checks, substring search, and frequency counting with hash maps.</p><h3>Important concepts</h3><ul><li>Immutability and interning</li><li>StringBuilder vs String concatenation</li><li>Two-pointer string algorithms</li></ul>',
   'EASY', 20, 2),
  (23, 3, 'Linked Lists', 'Nodes connected by pointers.',
   '<p>A <strong>linked list</strong> stores elements in nodes, each pointing to the next (singly) or both neighbors (doubly). Insertion and deletion are O(1) once the node is found, but access is O(n).</p><p>Linked lists shine when frequent insertions at the ends matter, and they power stacks, queues, and adjacency lists.</p><h3>Important concepts</h3><ul><li>Singly vs doubly linked</li><li>Pointer manipulation (reversal, merging)</li><li>Linked vs array trade-offs</li></ul>',
   'MEDIUM', 35, 3),
  (24, 3, 'Stacks', 'Last in, first out.',
   '<p>A <strong>stack</strong> is a LIFO structure supporting push, pop, and peek, usually in O(1). It is implemented with arrays or linked lists.</p><p>Stacks drive expression evaluation, undo/redo, function calls (the call stack), and balanced-parenthesis checks.</p><h3>Important concepts</h3><ul><li>LIFO semantics</li><li>Array vs linked implementation</li><li>Classic stack problems</li></ul>',
   'MEDIUM', 30, 4),
  (25, 3, 'Queues', 'First in, first out.',
   '<p>A <strong>queue</strong> is a FIFO structure with enqueue and dequeue operations. Circular queues reuse array space, and deques allow both ends.</p><p>Queues power breadth-first search, scheduling, buffering, and task queues.</p><h3>Important concepts</h3><ul><li>FIFO semantics</li><li>Circular queues and deques</li><li>Priority queues</li></ul>',
   'MEDIUM', 30, 5),
  (26, 3, 'Hash Maps', 'Constant-time lookups via hashing.',
   '<p>A <strong>hash map</strong> stores key-value pairs using a hash function that maps keys to buckets, giving O(1) average lookup, insert, and delete.</p><p>Collisions are handled with chaining or open addressing, and a good load factor triggers resizing. Hash maps are the workhorse of frequency counting and caching.</p><h3>Important concepts</h3><ul><li>Hash functions and buckets</li><li>Collision handling</li><li>Load factor and resizing</li></ul>',
   'MEDIUM', 30, 6),
  (27, 3, 'Recursion', 'Functions that call themselves.',
   '<p><strong>Recursion</strong> solves a problem by reducing it to a smaller version of itself. Every recursive function needs a base case that stops the recursion and a recursive case that moves toward it.</p><p>The call stack frames each call, so deep recursion can overflow; many recursive algorithms convert cleanly to iteration or memoized forms.</p><h3>Important concepts</h3><ul><li>Base case and recursive case</li><li>The call stack</li><li>Recursion vs iteration</li></ul>',
   'MEDIUM', 35, 7),
  (28, 3, 'Dynamic Programming', 'Optimal substructure and overlapping subproblems.',
   '<p><strong>Dynamic programming</strong> solves problems that combine optimal substructure with overlapping subproblems, storing subproblem answers instead of recomputing them.</p><p>Top-down DP uses memoization; bottom-up DP builds a table iteratively. Classic examples: Fibonacci, knapsack, and edit distance.</p><h3>Important concepts</h3><ul><li>Optimal substructure</li><li>Memoization vs tabulation</li><li>State definition and transitions</li></ul>',
   'HARD', 50, 8);

-- ---------------------------------------------------------------------
-- Part 4: learning resources (2 per topic, stored URLs, real documentation)
-- ---------------------------------------------------------------------
INSERT INTO learning_resources (id, topic_id, title, type, url, description, display_order) VALUES
  (1, 1, 'MySQL: What is MySQL', 'DOCUMENTATION', 'https://dev.mysql.com/doc/refman/8.0/en/what-is-mysql.html', 'Official MySQL introduction', 1),
  (2, 1, 'Database (Wikipedia)', 'ARTICLE', 'https://en.wikipedia.org/wiki/Database', 'History and concepts of databases', 2),
  (3, 2, 'Database Management System (Wikipedia)', 'ARTICLE', 'https://en.wikipedia.org/wiki/Database_management_system', 'DBMS architecture overview', 1),
  (4, 2, 'MySQL Server Architecture (Manual)', 'DOCUMENTATION', 'https://dev.mysql.com/doc/refman/8.0/en/pluggable-storage-overview.html', 'Official storage engine overview', 2),
  (5, 3, 'Entity-Relationship Model (Wikipedia)', 'ARTICLE', 'https://en.wikipedia.org/wiki/Entity%E2%80%93relationship_model', 'ER diagram notation and examples', 1),
  (6, 3, 'ER Diagrams in MySQL Workbench', 'DOCUMENTATION', 'https://dev.mysql.com/doc/workbench/en/wb-using-er-diagrams.html', 'Build ER diagrams with MySQL Workbench', 2),
  (7, 4, 'Relational Model (Wikipedia)', 'ARTICLE', 'https://en.wikipedia.org/wiki/Relational_model', 'Formal relational model', 1),
  (8, 4, 'MySQL: Creating Tables', 'DOCUMENTATION', 'https://dev.mysql.com/doc/refman/8.0/en/creating-tables.html', 'CREATE TABLE reference', 2),
  (9, 5, 'Candidate Key (Wikipedia)', 'ARTICLE', 'https://en.wikipedia.org/wiki/Candidate_key', 'Key terminology explained', 1),
  (10, 5, 'MySQL: Primary and Foreign Keys', 'DOCUMENTATION', 'https://dev.mysql.com/doc/refman/8.0/en/constraint-primary-key.html', 'Official key constraints reference', 2),
  (11, 6, 'Database Normalization (Wikipedia)', 'ARTICLE', 'https://en.wikipedia.org/wiki/Database_normalization', 'Normal forms with examples', 1),
  (12, 6, 'DBMS Course Playlist (Gate Smashers)', 'VIDEO', 'https://www.youtube.com/playlist?list=PLxCzCOWd7aiFAN6I8CuViBuCdJgiOkT2Y', 'Video series covering normalization', 2),
  (13, 7, 'MySQL: SQL Statements', 'DOCUMENTATION', 'https://dev.mysql.com/doc/refman/8.0/en/sql-statements.html', 'Complete SQL statement reference', 1),
  (14, 7, 'SQL (Wikipedia)', 'ARTICLE', 'https://en.wikipedia.org/wiki/SQL', 'SQL language overview', 2),
  (15, 8, 'MySQL: JOIN Clause', 'DOCUMENTATION', 'https://dev.mysql.com/doc/refman/8.0/en/join.html', 'Official join syntax reference', 1),
  (16, 8, 'Join (SQL) (Wikipedia)', 'ARTICLE', 'https://en.wikipedia.org/wiki/Join_(SQL)', 'Join semantics with examples', 2),
  (17, 9, 'MySQL: InnoDB Transaction Model', 'DOCUMENTATION', 'https://dev.mysql.com/doc/refman/8.0/en/innodb-transaction-model.html', 'How transactions work in InnoDB', 1),
  (18, 9, 'Database Transaction (Wikipedia)', 'ARTICLE', 'https://en.wikipedia.org/wiki/Database_transaction', 'ACID in practice', 2),
  (19, 10, 'MySQL: Optimization and Indexes', 'DOCUMENTATION', 'https://dev.mysql.com/doc/refman/8.0/en/optimization-indexes.html', 'Official indexing guide', 1),
  (20, 10, 'Database Index (Wikipedia)', 'ARTICLE', 'https://en.wikipedia.org/wiki/Database_index', 'Index structures explained', 2),
  (21, 11, 'Getting Started with Java', 'DOCUMENTATION', 'https://docs.oracle.com/javase/tutorial/getStarted/index.html', 'Oracle official getting-started tutorial', 1),
  (22, 11, 'Java (Wikipedia)', 'ARTICLE', 'https://en.wikipedia.org/wiki/Java_(programming_language)', 'History and design of Java', 2),
  (23, 12, 'Java Tutorial: Variables', 'DOCUMENTATION', 'https://docs.oracle.com/javase/tutorial/java/nutsandbolts/variables.html', 'Variables and types tutorial', 1),
  (24, 12, 'Java Tutorial: Data Types', 'DOCUMENTATION', 'https://docs.oracle.com/javase/tutorial/java/nutsandbolts/datatypes.html', 'Primitive data types reference', 2),
  (25, 13, 'Java Tutorial: Control Flow', 'DOCUMENTATION', 'https://docs.oracle.com/javase/tutorial/java/nutsandbolts/flow.html', 'Branching and loop statements', 1),
  (26, 13, 'Java Tutorial: The for Statement', 'DOCUMENTATION', 'https://docs.oracle.com/javase/tutorial/java/nutsandbolts/for.html', 'Loop syntax reference', 2),
  (27, 14, 'Java Tutorial: Object-Oriented Concepts', 'DOCUMENTATION', 'https://docs.oracle.com/javase/tutorial/java/concepts/index.html', 'The four pillars in Java', 1),
  (28, 14, 'Java Course Playlist (CodeWithHarry)', 'VIDEO', 'https://www.youtube.com/playlist?list=PLu0W_9lII9agS67Uits0UnJyrYiXhDS6q', 'Full Java course in Hindi/English', 2),
  (29, 15, 'Java Tutorial: Classes and Objects', 'DOCUMENTATION', 'https://docs.oracle.com/javase/tutorial/java/javaOO/index.html', 'Classes, objects, constructors', 1),
  (30, 15, 'Java Tutorial: Objects', 'DOCUMENTATION', 'https://docs.oracle.com/javase/tutorial/java/javaOO/objectcreation.html', 'Creating and using objects', 2),
  (31, 16, 'Java Tutorial: Inheritance', 'DOCUMENTATION', 'https://docs.oracle.com/javase/tutorial/java/IandI/subclasses.html', 'extends, super, and overriding', 1),
  (32, 16, 'Inheritance (Wikipedia)', 'ARTICLE', 'https://en.wikipedia.org/wiki/Inheritance_(object-oriented_programming)', 'Inheritance concepts', 2),
  (33, 17, 'Java Tutorial: Polymorphism', 'DOCUMENTATION', 'https://docs.oracle.com/javase/tutorial/java/IandI/polymorphism.html', 'Dynamic dispatch explained', 1),
  (34, 17, 'Java Tutorial: Interfaces', 'DOCUMENTATION', 'https://docs.oracle.com/javase/tutorial/java/IandI/createinterface.html', 'Defining and implementing interfaces', 2),
  (35, 18, 'Java Tutorial: Exceptions', 'DOCUMENTATION', 'https://docs.oracle.com/javase/tutorial/essential/exceptions/index.html', 'Checked vs unchecked, try/catch', 1),
  (36, 18, 'Java Tutorial: try-with-resources', 'DOCUMENTATION', 'https://docs.oracle.com/javase/tutorial/essential/exceptions/tryResourceClose.html', 'Automatic resource closing', 2),
  (37, 19, 'Java Tutorial: Collections Intro', 'DOCUMENTATION', 'https://docs.oracle.com/javase/tutorial/collections/intro/index.html', 'Framework overview', 1),
  (38, 19, 'Java Tutorial: List Implementations', 'DOCUMENTATION', 'https://docs.oracle.com/javase/tutorial/collections/implementations/list.html', 'ArrayList vs LinkedList guidance', 2),
  (39, 20, 'Java Tutorial: Streams', 'DOCUMENTATION', 'https://docs.oracle.com/javase/tutorial/collections/streams/index.html', 'Stream pipelines and reductions', 1),
  (40, 20, 'Package java.util.stream', 'DOCUMENTATION', 'https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/stream/package-summary.html', 'JDK 21 streams API reference', 2),
  (41, 21, 'Array Data Structure (Wikipedia)', 'ARTICLE', 'https://en.wikipedia.org/wiki/Array_(data_structure)', 'Arrays in depth', 1),
  (42, 21, 'Arrays in Java (JavaTpoint)', 'ARTICLE', 'https://www.javatpoint.com/array-in-java', 'Java array examples', 2),
  (43, 22, 'String (Computer Science) (Wikipedia)', 'ARTICLE', 'https://en.wikipedia.org/wiki/String_(computer_science)', 'String theory and practice', 1),
  (44, 22, 'Java String API', 'DOCUMENTATION', 'https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/lang/String.html', 'JDK 21 String reference', 2),
  (45, 23, 'Linked List (Wikipedia)', 'ARTICLE', 'https://en.wikipedia.org/wiki/Linked_list', 'Singly and doubly linked lists', 1),
  (46, 23, 'LinkedList in Java', 'DOCUMENTATION', 'https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/LinkedList.html', 'JDK LinkedList API', 2),
  (47, 24, 'Stack (Wikipedia)', 'ARTICLE', 'https://en.wikipedia.org/wiki/Stack_(abstract_data_type)', 'Stack operations and applications', 1),
  (48, 24, 'Deque and ArrayDeque in Java', 'DOCUMENTATION', 'https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/ArrayDeque.html', 'Use ArrayDeque as a stack', 2),
  (49, 25, 'Queue (Wikipedia)', 'ARTICLE', 'https://en.wikipedia.org/wiki/Queue_(abstract_data_type)', 'Queue semantics and variants', 1),
  (50, 25, 'PriorityQueue in Java', 'DOCUMENTATION', 'https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/PriorityQueue.html', 'Heap-based priority queue API', 2),
  (51, 26, 'Hash Table (Wikipedia)', 'ARTICLE', 'https://en.wikipedia.org/wiki/Hash_table', 'Hashing, collisions, chaining', 1),
  (52, 26, 'HashMap in Java', 'DOCUMENTATION', 'https://docs.oracle.com/en/java/javase/21/docs/api/java.base/java/util/HashMap.html', 'JDK HashMap API and notes', 2),
  (53, 27, 'Recursion (Computer Science) (Wikipedia)', 'ARTICLE', 'https://en.wikipedia.org/wiki/Recursion_(computer_science)', 'Recursion fundamentals', 1),
  (54, 27, 'Recursion in Java (JavaTpoint)', 'ARTICLE', 'https://www.javatpoint.com/recursion-in-java', 'Recursive examples in Java', 2),
  (55, 28, 'Dynamic Programming (Wikipedia)', 'ARTICLE', 'https://en.wikipedia.org/wiki/Dynamic_programming', 'DP principles and examples', 1),
  (56, 28, 'DSA Course Playlist (CodeWithHarry)', 'VIDEO', 'https://www.youtube.com/playlist?list=PLu0W_9lII9ahIappRPN0MCAgtOu3lQjQi', 'Data structures and algorithms course', 2);

-- ---------------------------------------------------------------------
-- Part 4: topic progress
-- A: DBMS 1-8 (8/10 = 80%), Java 11-16 (6/10 = 60%), DSA 21-23 (3/8 = 38%) -> 17/28 = 61%
-- B: DBMS 1-3 (3/10 = 30%)
-- ---------------------------------------------------------------------
INSERT INTO topic_progress
  (id, user_id, topic_id, completed, progress_percentage, started_at, completed_at, last_accessed_at)
VALUES
  (1, 1, 1,  TRUE, 100, NOW() - INTERVAL 13 DAY, NOW() - INTERVAL 12 DAY, NOW() - INTERVAL 1 DAY),
  (2, 1, 2,  TRUE, 100, NOW() - INTERVAL 12 DAY, NOW() - INTERVAL 11 DAY, NOW() - INTERVAL 1 DAY),
  (3, 1, 3,  TRUE, 100, NOW() - INTERVAL 11 DAY, NOW() - INTERVAL 10 DAY, NOW() - INTERVAL 1 DAY),
  (4, 1, 4,  TRUE, 100, NOW() - INTERVAL 10 DAY, NOW() - INTERVAL 9 DAY,  NOW() - INTERVAL 1 DAY),
  (5, 1, 5,  TRUE, 100, NOW() - INTERVAL 9 DAY,  NOW() - INTERVAL 8 DAY,  NOW() - INTERVAL 1 DAY),
  (6, 1, 6,  TRUE, 100, NOW() - INTERVAL 8 DAY,  NOW() - INTERVAL 7 DAY,  NOW() - INTERVAL 1 DAY),
  (7, 1, 7,  TRUE, 100, NOW() - INTERVAL 7 DAY,  NOW() - INTERVAL 6 DAY,  NOW() - INTERVAL 1 DAY),
  (8, 1, 8,  TRUE, 100, NOW() - INTERVAL 6 DAY,  NOW() - INTERVAL 5 DAY,  NOW() - INTERVAL 1 DAY),
  (9, 1, 11, TRUE, 100, NOW() - INTERVAL 12 DAY, NOW() - INTERVAL 11 DAY, NOW() - INTERVAL 2 DAY),
  (10, 1, 12, TRUE, 100, NOW() - INTERVAL 11 DAY, NOW() - INTERVAL 10 DAY, NOW() - INTERVAL 2 DAY),
  (11, 1, 13, TRUE, 100, NOW() - INTERVAL 10 DAY, NOW() - INTERVAL 9 DAY,  NOW() - INTERVAL 2 DAY),
  (12, 1, 14, TRUE, 100, NOW() - INTERVAL 9 DAY,  NOW() - INTERVAL 8 DAY,  NOW() - INTERVAL 2 DAY),
  (13, 1, 15, TRUE, 100, NOW() - INTERVAL 8 DAY,  NOW() - INTERVAL 7 DAY,  NOW() - INTERVAL 2 DAY),
  (14, 1, 16, TRUE, 100, NOW() - INTERVAL 7 DAY,  NOW() - INTERVAL 6 DAY,  NOW() - INTERVAL 2 DAY),
  (15, 1, 21, TRUE, 100, NOW() - INTERVAL 14 DAY, NOW() - INTERVAL 13 DAY, NOW() - INTERVAL 3 DAY),
  (16, 1, 22, TRUE, 100, NOW() - INTERVAL 13 DAY, NOW() - INTERVAL 12 DAY, NOW() - INTERVAL 3 DAY),
  (17, 1, 23, TRUE, 100, NOW() - INTERVAL 12 DAY, NOW() - INTERVAL 11 DAY, NOW() - INTERVAL 3 DAY),
  (18, 2, 1,  TRUE, 100, NOW() - INTERVAL 6 DAY,  NOW() - INTERVAL 5 DAY,  NOW() - INTERVAL 1 DAY),
  (19, 2, 2,  TRUE, 100, NOW() - INTERVAL 5 DAY,  NOW() - INTERVAL 4 DAY,  NOW() - INTERVAL 1 DAY),
  (20, 2, 3,  TRUE, 100, NOW() - INTERVAL 4 DAY,  NOW() - INTERVAL 3 DAY,  NOW() - INTERVAL 1 DAY);

-- ---------------------------------------------------------------------
-- Coding (unchanged from Part 3)
-- ---------------------------------------------------------------------
INSERT INTO coding_progress (id, user_id, current_streak, longest_streak, last_activity_date) VALUES
  (1, 1, 7, 12, CURDATE()),
  (2, 2, 2, 5, CURDATE() - INTERVAL 1 DAY);

INSERT INTO coding_submissions (id, user_id, problem_name, difficulty, status, xp_earned, created_at) VALUES
  (1, 1, 'Two Sum', 'EASY', 'SOLVED', 20, NOW() - INTERVAL 29 DAY),
  (2, 1, 'Palindrome Number', 'EASY', 'SOLVED', 20, NOW() - INTERVAL 28 DAY),
  (3, 1, 'Valid Parentheses', 'EASY', 'SOLVED', 20, NOW() - INTERVAL 27 DAY),
  (4, 1, 'Merge Two Sorted Lists', 'EASY', 'SOLVED', 20, NOW() - INTERVAL 26 DAY),
  (5, 1, 'Best Time to Buy and Sell Stock', 'EASY', 'SOLVED', 20, NOW() - INTERVAL 25 DAY),
  (6, 1, 'Valid Anagram', 'EASY', 'SOLVED', 20, NOW() - INTERVAL 24 DAY),
  (7, 1, 'Climbing Stairs', 'EASY', 'SOLVED', 20, NOW() - INTERVAL 23 DAY),
  (8, 1, 'Binary Search', 'EASY', 'SOLVED', 20, NOW() - INTERVAL 22 DAY),
  (9, 1, 'Remove Duplicates from Sorted Array', 'EASY', 'SOLVED', 20, NOW() - INTERVAL 21 DAY),
  (10, 1, 'Majority Element', 'EASY', 'SOLVED', 20, NOW() - INTERVAL 20 DAY),
  (11, 1, 'Reverse Linked List', 'EASY', 'SOLVED', 20, NOW() - INTERVAL 19 DAY),
  (12, 1, 'Contains Duplicate', 'EASY', 'SOLVED', 20, NOW() - INTERVAL 18 DAY),
  (13, 1, 'Missing Number', 'EASY', 'SOLVED', 20, NOW() - INTERVAL 17 DAY),
  (14, 1, 'Fizz Buzz', 'EASY', 'SOLVED', 20, NOW() - INTERVAL 16 DAY),
  (15, 1, 'Single Number', 'EASY', 'SOLVED', 20, NOW() - INTERVAL 15 DAY),
  (16, 1, 'Longest Substring Without Repeating Characters', 'MEDIUM', 'SOLVED', 30, NOW() - INTERVAL 14 DAY),
  (17, 1, '3Sum', 'MEDIUM', 'SOLVED', 30, NOW() - INTERVAL 13 DAY),
  (18, 1, 'Group Anagrams', 'MEDIUM', 'SOLVED', 30, NOW() - INTERVAL 12 DAY),
  (19, 1, 'Kth Largest Element in an Array', 'MEDIUM', 'SOLVED', 30, NOW() - INTERVAL 11 DAY),
  (20, 1, 'Coin Change', 'MEDIUM', 'SOLVED', 30, NOW() - INTERVAL 10 DAY),
  (21, 1, 'Longest Palindromic Substring', 'MEDIUM', 'SOLVED', 30, NOW() - INTERVAL 9 DAY),
  (22, 1, 'Rotate Image', 'MEDIUM', 'SOLVED', 30, NOW() - INTERVAL 8 DAY),
  (23, 1, 'Container With Most Water', 'MEDIUM', 'SOLVED', 30, NOW() - INTERVAL 7 DAY),
  (24, 1, 'Jump Game', 'MEDIUM', 'SOLVED', 30, NOW() - INTERVAL 6 DAY),
  (25, 1, 'Course Schedule', 'MEDIUM', 'SOLVED', 30, NOW() - INTERVAL 5 DAY),
  (26, 1, 'Validate Binary Search Tree', 'MEDIUM', 'SOLVED', 30, NOW() - INTERVAL 4 DAY),
  (27, 1, 'Design Add and Search Words Data Structure', 'MEDIUM', 'SOLVED', 30, NOW() - INTERVAL 3 DAY),
  (28, 1, 'Merge k Sorted Lists', 'HARD', 'SOLVED', 50, NOW() - INTERVAL 10 DAY),
  (29, 1, 'Trapping Rain Water', 'HARD', 'SOLVED', 50, NOW() - INTERVAL 9 DAY),
  (30, 1, 'Word Ladder', 'HARD', 'SOLVED', 50, NOW() - INTERVAL 8 DAY),
  (31, 1, 'Median of Two Sorted Arrays', 'HARD', 'SOLVED', 50, NOW() - INTERVAL 7 DAY),
  (32, 1, 'Serialize and Deserialize Binary Tree', 'HARD', 'SOLVED', 50, NOW() - INTERVAL 6 DAY),
  (33, 1, 'Sliding Window Maximum', 'HARD', 'SOLVED', 50, NOW() - INTERVAL 5 DAY),
  (34, 1, 'Longest Valid Parentheses', 'HARD', 'SOLVED', 50, NOW() - INTERVAL 4 DAY),
  (35, 1, 'Palindrome Pairs', 'HARD', 'SOLVED', 50, NOW() - INTERVAL 3 DAY),
  (36, 1, 'Regular Expression Matching', 'HARD', 'ATTEMPTED', 5, NOW() - INTERVAL 13 DAY),
  (37, 1, 'Burst Balloons', 'HARD', 'ATTEMPTED', 5, NOW() - INTERVAL 12 DAY),
  (38, 1, 'LRU Cache', 'MEDIUM', 'ATTEMPTED', 5, NOW() - INTERVAL 11 DAY),
  (39, 1, 'Find Median from Data Stream', 'HARD', 'ATTEMPTED', 5, NOW() - INTERVAL 10 DAY),
  (40, 1, 'Minimum Window Substring', 'HARD', 'ATTEMPTED', 5, NOW() - INTERVAL 9 DAY),
  (41, 1, 'Maximal Rectangle', 'HARD', 'ATTEMPTED', 5, NOW() - INTERVAL 8 DAY),
  (42, 1, 'Decode Ways', 'MEDIUM', 'ATTEMPTED', 5, NOW() - INTERVAL 7 DAY),
  (43, 1, 'Word Search II', 'HARD', 'ATTEMPTED', 5, NOW() - INTERVAL 6 DAY),
  (44, 1, 'Edit Distance', 'MEDIUM', 'ATTEMPTED', 5, NOW() - INTERVAL 5 DAY),
  (45, 1, 'Russian Doll Envelopes', 'HARD', 'ATTEMPTED', 5, NOW() - INTERVAL 4 DAY),
  (46, 1, 'Largest Rectangle in Histogram', 'HARD', 'ATTEMPTED', 5, NOW() - INTERVAL 3 DAY),
  (47, 1, 'Candy', 'HARD', 'ATTEMPTED', 5, NOW() - INTERVAL 2 DAY),
  (48, 1, 'Shortest Palindrome', 'HARD', 'ATTEMPTED', 5, NOW() - INTERVAL 1 DAY),
  (49, 2, 'Two Sum', 'EASY', 'SOLVED', 20, NOW() - INTERVAL 9 DAY),
  (50, 2, 'Valid Parentheses', 'EASY', 'SOLVED', 20, NOW() - INTERVAL 8 DAY),
  (51, 2, 'Climbing Stairs', 'EASY', 'SOLVED', 20, NOW() - INTERVAL 7 DAY),
  (52, 2, '3Sum', 'MEDIUM', 'SOLVED', 30, NOW() - INTERVAL 6 DAY),
  (53, 2, 'Coin Change', 'MEDIUM', 'SOLVED', 30, NOW() - INTERVAL 5 DAY),
  (54, 2, 'Merge k Sorted Lists', 'HARD', 'SOLVED', 50, NOW() - INTERVAL 4 DAY),
  (55, 2, 'LRU Cache', 'MEDIUM', 'ATTEMPTED', 5, NOW() - INTERVAL 3 DAY),
  (56, 2, 'Decode Ways', 'MEDIUM', 'ATTEMPTED', 5, NOW() - INTERVAL 2 DAY),
  (57, 2, 'Word Search II', 'HARD', 'ATTEMPTED', 5, NOW() - INTERVAL 1 DAY);

-- ---------------------------------------------------------------------
-- Part 6: coding arena (languages, problems, test cases, progress)
-- Solutions read input from stdin and write the answer to stdout.
-- ---------------------------------------------------------------------
INSERT INTO coding_languages (id, name, display_name, version, default_starter_code, active) VALUES
  (1, 'java', 'Java', 'OpenJDK 21',
   'import java.util.*;\n\npublic class Main {\n    public static void main(String[] args) {\n        // Read input from stdin, write the answer to stdout.\n        Scanner sc = new Scanner(System.in);\n        while (sc.hasNextLine()) {\n            String line = sc.nextLine();\n            if (line.isEmpty()) continue;\n            System.out.println(line);\n        }\n        sc.close();\n    }\n}', TRUE),
  (2, 'python', 'Python', 'Python 3',
   'import sys\n\ndef main():\n    # Read input from stdin, write the answer to stdout.\n    lines = sys.stdin.read().splitlines()\n    for line in lines:\n        print(line)\n\nif __name__ == "__main__":\n    main()', TRUE),
  (3, 'javascript', 'JavaScript', 'Node.js 24',
   'const readline = require("readline");\n\nconst rl = readline.createInterface({ input: process.stdin, output: process.stdout });\n\n// Read input from stdin, write the answer to stdout.\nrl.on("line", (line) => {\n  console.log(line);\n});', TRUE);

INSERT INTO coding_problems (id, slug, title, description, difficulty, topic, sample_input, sample_output,
  starter_code_java, starter_code_python, starter_code_js, xp_reward, time_limit_ms, memory_limit_kb, display_order) VALUES
  (1, 'two-sum', 'Two Sum',
   'Given an array of integers nums and an integer target, return the indices (0-based) of the two numbers that add up to target.\nThere is exactly one solution, and you may not use the same element twice. Print the two indices separated by a space (smaller index first).\n\nInput format:\nLine 1: integer n (2 <= n <= 10000)\nLine 2: n space-separated integers nums[i] (-1e9 <= nums[i] <= 1e9)\nLine 3: integer target (-1e9 <= target <= 1e9)\n\nOutput format:\nTwo space-separated integers i j with i < j, such that nums[i] + nums[j] = target.',
   'EASY', 'ARRAYS', '4\n2 7 11 15\n9', '0 1',
   (SELECT default_starter_code FROM coding_languages WHERE name = 'java'),
   (SELECT default_starter_code FROM coding_languages WHERE name = 'python'),
   (SELECT default_starter_code FROM coding_languages WHERE name = 'javascript'),
   10, 2000, 131072, 1),
  (2, 'valid-parentheses', 'Valid Parentheses',
   'Given a string s containing just the characters ( ) { } [ ], determine if the input string is valid.\nA string is valid if brackets close in the correct order and every closing bracket has a matching opening bracket of the same type.\n\nInput format:\nSingle line containing s (0 <= length <= 10000).\n\nOutput format:\ntrue if valid, false otherwise.',
   'EASY', 'STACK', '()[]{}', 'true',
   (SELECT default_starter_code FROM coding_languages WHERE name = 'java'),
   (SELECT default_starter_code FROM coding_languages WHERE name = 'python'),
   (SELECT default_starter_code FROM coding_languages WHERE name = 'javascript'),
   10, 2000, 131072, 2),
  (3, 'reverse-a-string', 'Reverse a String',
   'Given a string s, print it reversed.\n\nInput format:\nSingle line containing s (0 <= length <= 100000).\n\nOutput format:\nThe reversed string.',
   'EASY', 'STRINGS', 'hello', 'olleh',
   (SELECT default_starter_code FROM coding_languages WHERE name = 'java'),
   (SELECT default_starter_code FROM coding_languages WHERE name = 'python'),
   (SELECT default_starter_code FROM coding_languages WHERE name = 'javascript'),
   10, 2000, 131072, 3),
  (4, 'contains-duplicate', 'Contains Duplicate',
   'Given an integer array nums, print true if any value appears at least twice, false if every element is distinct.\n\nInput format:\nLine 1: integer n (1 <= n <= 100000)\nLine 2: n space-separated integers.\n\nOutput format:\ntrue or false.',
   'EASY', 'ARRAYS', '4\n1 2 3 1', 'true',
   (SELECT default_starter_code FROM coding_languages WHERE name = 'java'),
   (SELECT default_starter_code FROM coding_languages WHERE name = 'python'),
   (SELECT default_starter_code FROM coding_languages WHERE name = 'javascript'),
   10, 2000, 131072, 4),
  (5, 'binary-search', 'Binary Search',
   'Given a sorted (ascending) integer array nums and a target value, print the 0-based index of target if present, otherwise print -1.\n\nInput format:\nLine 1: integer n (1 <= n <= 100000)\nLine 2: n space-separated integers sorted ascending\nLine 3: integer target\n\nOutput format:\nIndex of target, or -1.',
   'EASY', 'SEARCHING', '5\n1 2 3 4 5\n3', '2',
   (SELECT default_starter_code FROM coding_languages WHERE name = 'java'),
   (SELECT default_starter_code FROM coding_languages WHERE name = 'python'),
   (SELECT default_starter_code FROM coding_languages WHERE name = 'javascript'),
   10, 2000, 131072, 5),
  (6, 'longest-substring-without-repeating-characters', 'Longest Substring Without Repeating Characters',
   'Given a string s, find the length of the longest substring without repeating characters.\n\nInput format:\nSingle line containing s (0 <= length <= 50000).\n\nOutput format:\nThe length of the longest substring without repeating characters.',
   'MEDIUM', 'STRINGS', 'abcabcbb', '3',
   (SELECT default_starter_code FROM coding_languages WHERE name = 'java'),
   (SELECT default_starter_code FROM coding_languages WHERE name = 'python'),
   (SELECT default_starter_code FROM coding_languages WHERE name = 'javascript'),
   20, 3000, 131072, 6),
  (7, 'container-with-most-water', 'Container With Most Water',
   'Given n non-negative integers height[0..n-1] representing vertical lines, find two lines that together with the x-axis form a container that holds the most water.\n\nInput format:\nLine 1: integer n (2 <= n <= 100000)\nLine 2: n space-separated heights (0 <= height[i] <= 10000)\n\nOutput format:\nThe maximum amount of water the container can store.',
   'MEDIUM', 'ARRAYS', '9\n1 8 6 2 5 4 8 3 7', '49',
   (SELECT default_starter_code FROM coding_languages WHERE name = 'java'),
   (SELECT default_starter_code FROM coding_languages WHERE name = 'python'),
   (SELECT default_starter_code FROM coding_languages WHERE name = 'javascript'),
   20, 3000, 131072, 7),
  (8, 'coin-change', 'Coin Change',
   'Given coin denominations and an amount, print the fewest number of coins needed to make up that amount, or -1 if it cannot be made up.\n\nInput format:\nLine 1: integer n (1 <= n <= 12) number of coin types\nLine 2: n space-separated denominations (1 <= coin <= 10000)\nLine 3: integer amount (0 <= amount <= 100000)\n\nOutput format:\nFewest coins needed, or -1. Amount 0 needs 0 coins.',
   'MEDIUM', 'DP', '3\n1 2 5\n11', '3',
   (SELECT default_starter_code FROM coding_languages WHERE name = 'java'),
   (SELECT default_starter_code FROM coding_languages WHERE name = 'python'),
   (SELECT default_starter_code FROM coding_languages WHERE name = 'javascript'),
   20, 3000, 131072, 8),
  (9, 'trapping-rain-water', 'Trapping Rain Water',
   'Given n non-negative integers representing an elevation map where the width of each bar is 1, compute how much water it can trap after raining.\n\nInput format:\nLine 1: integer n (1 <= n <= 20000)\nLine 2: n space-separated heights (0 <= height[i] <= 100000)\n\nOutput format:\nThe total units of trapped water.',
   'HARD', 'ARRAYS', '12\n0 1 0 2 1 0 1 3 2 1 2 1', '6',
   (SELECT default_starter_code FROM coding_languages WHERE name = 'java'),
   (SELECT default_starter_code FROM coding_languages WHERE name = 'python'),
   (SELECT default_starter_code FROM coding_languages WHERE name = 'javascript'),
   30, 4000, 131072, 9),
  (10, 'sliding-window-maximum', 'Sliding Window Maximum',
   'Given an array nums and an integer k, print the maximum of every contiguous window of size k (there are n-k+1 windows).\n\nInput format:\nLine 1: integer n (1 <= n <= 100000)\nLine 2: n space-separated integers\nLine 3: integer k (1 <= k <= n)\n\nOutput format:\nn-k+1 space-separated integers: the maximum of each window.',
   'HARD', 'ARRAYS', '8\n1 3 -1 -3 5 3 6 7\n3', '3 3 5 5 6 7',
   (SELECT default_starter_code FROM coding_languages WHERE name = 'java'),
   (SELECT default_starter_code FROM coding_languages WHERE name = 'python'),
   (SELECT default_starter_code FROM coding_languages WHERE name = 'javascript'),
   30, 4000, 131072, 10);

INSERT INTO coding_test_cases (problem_id, input, expected_output, is_hidden, display_order) VALUES
  (1, '4\n2 7 11 15\n9',    '0 1', FALSE, 1),
  (1, '3\n3 2 4\n6',        '1 2', FALSE, 2),
  (1, '5\n3 3 5 1 4\n6',    '0 1', FALSE, 3),
  (1, '2\n5 5\n10',         '0 1', TRUE,  4),
  (1, '6\n-3 4 3 90 1 0\n0', '0 2', TRUE, 5),
  (1, '6\n0 0 3 4 5 6\n10', '3 5', TRUE,  6),
  (2, '()[]{}', 'true',  FALSE, 1),
  (2, '([)]',   'false', FALSE, 2),
  (2, '(]',     'false', FALSE, 3),
  (2, '',       'true',  TRUE,  4),
  (2, '((()))', 'true',  TRUE,  5),
  (2, '{[]}()', 'true',  TRUE,  6),
  (2, ')()',    'false', TRUE,  7),
  (3, 'hello',      'olleh',         FALSE, 1),
  (3, 'A man a plan', 'nalp a nam A', FALSE, 2),
  (3, '12345',      '54321',         FALSE, 3),
  (3, 'a',          'a',             TRUE,  4),
  (3, '',           '',              TRUE,  5),
  (3, 'racecar',    'racecar',       TRUE,  6),
  (4, '4\n1 2 3 1', 'true',  FALSE, 1),
  (4, '3\n1 2 3',   'false', FALSE, 2),
  (4, '5\n1 1 1 3 3', 'true', FALSE, 3),
  (4, '2\n7 7',     'true',  TRUE,  4),
  (4, '1\n42',      'false', TRUE,  5),
  (4, '6\n1 2 3 4 5 6', 'false', TRUE, 6),
  (5, '5\n1 2 3 4 5\n3',       '2',  FALSE, 1),
  (5, '4\n10 20 30 40\n30',    '2',  FALSE, 2),
  (5, '4\n10 20 30 40\n10',    '0',  FALSE, 3),
  (5, '4\n10 20 30 40\n35',    '-1', TRUE,  4),
  (5, '1\n5\n5',               '0',  TRUE,  5),
  (5, '6\n1 3 5 7 9 11\n8',    '-1', TRUE,  6),
  (6, 'abcabcbb', '3', FALSE, 1),
  (6, 'bbbbb',    '1', FALSE, 2),
  (6, 'pwwkew',   '3', FALSE, 3),
  (6, '',         '0', TRUE,  4),
  (6, 'dvdf',     '3', TRUE,  5),
  (6, 'abba',     '2', TRUE,  6),
  (6, ' ',        '1', TRUE,  7),
  (7, '9\n1 8 6 2 5 4 8 3 7', '49', FALSE, 1),
  (7, '2\n1 1',               '1',  FALSE, 2),
  (7, '4\n4 3 2 1',           '4',  FALSE, 3),
  (7, '5\n1 2 1 2 1',         '4',  TRUE,  4),
  (7, '3\n3 0 3',             '6',  TRUE,  5),
  (7, '7\n2 3 4 5 18 17 6',   '16', TRUE,  6),
  (8, '3\n1 2 5\n11',       '3', FALSE, 1),
  (8, '1\n2\n3',            '-1', FALSE, 2),
  (8, '4\n1 2 5 10\n10',    '1', FALSE, 3),
  (8, '1\n1\n0',            '0', TRUE,  4),
  (8, '3\n1 5 11\n15',      '3', TRUE,  5),
  (8, '5\n1 3 4 5 2\n7',    '2', TRUE,  6),
  (9, '12\n0 1 0 2 1 0 1 3 2 1 2 1', '6', FALSE, 1),
  (9, '3\n4 2 3',                    '1', FALSE, 2),
  (9, '2\n1 2',                      '0', FALSE, 3),
  (9, '5\n3 0 0 2 4',                '7', TRUE,  4),
  (9, '4\n5 0 5 0',                  '5', TRUE,  5),
  (9, '7\n0 0 0 0 0 0 0',            '0', TRUE,  6),
  (10, '8\n1 3 -1 -3 5 3 6 7\n3', '3 3 5 5 6 7', FALSE, 1),
  (10, '1\n1\n1',                '1',            FALSE, 2),
  (10, '5\n1 2 3 4 5\n2',        '2 3 4 5',      FALSE, 3),
  (10, '4\n4 3 2 1\n2',          '4 3 2',        TRUE,  4),
  (10, '6\n2 1 4 3 6 5\n3',      '4 4 6 6',      TRUE,  5),
  (10, '5\n-1 -2 -3 -4 -5\n2',   '-1 -2 -3 -4',  TRUE,  6);

INSERT INTO user_coding_progress (id, user_id, problem_id, solved, attempts, first_solved_at, last_submitted_at) VALUES
  (1,  1, 1, TRUE, 1, NOW() - INTERVAL 29 DAY, NOW() - INTERVAL 29 DAY),
  (2,  1, 2, TRUE, 1, NOW() - INTERVAL 27 DAY, NOW() - INTERVAL 27 DAY),
  (3,  1, 3, TRUE, 1, NOW() - INTERVAL 26 DAY, NOW() - INTERVAL 26 DAY),
  (4,  1, 4, TRUE, 1, NOW() - INTERVAL 18 DAY, NOW() - INTERVAL 18 DAY),
  (5,  1, 5, TRUE, 1, NOW() - INTERVAL 22 DAY, NOW() - INTERVAL 22 DAY),
  (6,  1, 6, TRUE, 1, NOW() - INTERVAL 14 DAY, NOW() - INTERVAL 14 DAY),
  (7,  1, 8, FALSE, 2, NULL, NOW() - INTERVAL 10 DAY),
  (8,  1, 7, FALSE, 1, NULL, NOW() - INTERVAL 7 DAY),
  (9,  2, 1, TRUE, 1, NOW() - INTERVAL 9 DAY, NOW() - INTERVAL 9 DAY),
  (10, 2, 2, TRUE, 1, NOW() - INTERVAL 8 DAY, NOW() - INTERVAL 8 DAY),
  (11, 2, 5, FALSE, 1, NULL, NOW() - INTERVAL 3 DAY);

INSERT INTO coding_topic_progress (id, user_id, topic, solved_count) VALUES
  (1, 1, 'ARRAYS', 2),
  (2, 1, 'STACK', 1),
  (3, 1, 'STRINGS', 2),
  (4, 1, 'SEARCHING', 1),
  (5, 2, 'ARRAYS', 1),
  (6, 2, 'STACK', 1);

INSERT INTO coding_activity_days (id, user_id, activity_date, problems_solved) VALUES
  (1, 1, CURDATE() - INTERVAL 6 DAY, 1),
  (2, 1, CURDATE() - INTERVAL 5 DAY, 1),
  (3, 1, CURDATE() - INTERVAL 4 DAY, 1),
  (4, 1, CURDATE() - INTERVAL 3 DAY, 1),
  (5, 1, CURDATE() - INTERVAL 2 DAY, 1),
  (6, 1, CURDATE() - INTERVAL 1 DAY, 1),
  (7, 1, CURDATE(), 1),
  (8, 2, CURDATE() - INTERVAL 2 DAY, 1),
  (9, 2, CURDATE() - INTERVAL 1 DAY, 1);

-- ---------------------------------------------------------------------
-- XP ledger: coding rows (no reference) + classroom TOPIC_COMPLETED rows
-- (source=TOPIC_COMPLETED, reference_id=topic_id). EASY=10, MEDIUM=20, HARD=30.
-- A coding: 1060+65 = 1125.  A classroom: 130 (DBMS 1-8) + 90 (Java 11-16) + 40 (DSA 21-23) = 260
-- B coding: 170+15 = 185.      B classroom: 40 (DBMS 1-3)
-- ---------------------------------------------------------------------
INSERT INTO xp_transactions (id, user_id, amount, source, reference_id, created_at) VALUES
  (1,  1, 1060, 'CODING_SOLVED',    NULL, NOW() - INTERVAL 30 DAY),
  (2,  1, 65,   'CODING_ATTEMPTED', NULL, NOW() - INTERVAL 30 DAY),
  (3,  2, 170,  'CODING_SOLVED',    NULL, NOW() - INTERVAL 10 DAY),
  (4,  2, 15,   'CODING_ATTEMPTED', NULL, NOW() - INTERVAL 10 DAY),
  (5,  1, 10,   'TOPIC_COMPLETED', 1,  NOW() - INTERVAL 12 DAY),
  (6,  1, 10,   'TOPIC_COMPLETED', 2,  NOW() - INTERVAL 11 DAY),
  (7,  1, 20,   'TOPIC_COMPLETED', 3,  NOW() - INTERVAL 10 DAY),
  (8,  1, 20,   'TOPIC_COMPLETED', 4,  NOW() - INTERVAL 9 DAY),
  (9,  1, 20,   'TOPIC_COMPLETED', 5,  NOW() - INTERVAL 8 DAY),
  (10, 1, 20,   'TOPIC_COMPLETED', 6,  NOW() - INTERVAL 7 DAY),
  (11, 1, 10,   'TOPIC_COMPLETED', 7,  NOW() - INTERVAL 6 DAY),
  (12, 1, 20,   'TOPIC_COMPLETED', 8,  NOW() - INTERVAL 5 DAY),
  (13, 1, 10,   'TOPIC_COMPLETED', 11, NOW() - INTERVAL 11 DAY),
  (14, 1, 10,   'TOPIC_COMPLETED', 12, NOW() - INTERVAL 10 DAY),
  (15, 1, 10,   'TOPIC_COMPLETED', 13, NOW() - INTERVAL 9 DAY),
  (16, 1, 20,   'TOPIC_COMPLETED', 14, NOW() - INTERVAL 8 DAY),
  (17, 1, 20,   'TOPIC_COMPLETED', 15, NOW() - INTERVAL 7 DAY),
  (18, 1, 20,   'TOPIC_COMPLETED', 16, NOW() - INTERVAL 6 DAY),
  (19, 1, 10,   'TOPIC_COMPLETED', 21, NOW() - INTERVAL 13 DAY),
  (20, 1, 10,   'TOPIC_COMPLETED', 22, NOW() - INTERVAL 12 DAY),
  (21, 1, 20,   'TOPIC_COMPLETED', 23, NOW() - INTERVAL 11 DAY),
  (22, 2, 10,   'TOPIC_COMPLETED', 1,  NOW() - INTERVAL 5 DAY),
  (23, 2, 10,   'TOPIC_COMPLETED', 2,  NOW() - INTERVAL 4 DAY),
  (24, 2, 20,   'TOPIC_COMPLETED', 3,  NOW() - INTERVAL 3 DAY);

-- ---------------------------------------------------------------------
-- Roadmaps (Part 5: personalized roadmap shape; A and B keep their
-- Part 3 statuses so dashboard tests stay valid. New generation uses
-- LOCKED/AVAILABLE statuses + topic_id links).
-- ---------------------------------------------------------------------
INSERT INTO roadmaps (id, user_id, name, description, career_goal, dream_company, status, overall_progress, version, generated_by, created_at) VALUES
  (1, 1, 'Full-Stack Developer Roadmap', 'Step-by-step path to full-stack developer roles.', 'Software Developer', 'Google', 'ACTIVE', 48, 1, 'SYSTEM', NOW() - INTERVAL 30 DAY),
  (2, 2, 'Data Science Roadmap', 'Step-by-step path to data science roles.', 'Data Scientist', 'Amazon', 'ACTIVE', 40, 1, 'SYSTEM', NOW() - INTERVAL 10 DAY);

INSERT INTO roadmap_milestones
  (id, roadmap_id, user_id, title, description, category, sequence, status, progress_percentage, estimated_hours, difficulty, topic_id, created_at)
VALUES
  (1,  1, 1, 'Web Fundamentals',        'How the web works: HTTP, DNS, browsers.',            'FOUNDATION', 1,  'COMPLETED', 100, 8,  'EASY',   NULL, NOW() - INTERVAL 29 DAY),
  (2,  1, 1, 'HTML & CSS',              'Semantic HTML, responsive CSS, flexbox/grid.',       'PROGRAMMING', 2, 'COMPLETED', 100, 12, 'EASY',   NULL, NOW() - INTERVAL 28 DAY),
  (3,  1, 1, 'JavaScript Basics',       'Syntax, DOM, events, ES6+ features.',                'PROGRAMMING', 3, 'COMPLETED', 100, 15, 'EASY',   NULL, NOW() - INTERVAL 27 DAY),
  (4,  1, 1, 'Git & GitHub',            'Version control, branching, pull requests.',        'FOUNDATION', 4, 'COMPLETED', 100, 6,  'EASY',   NULL, NOW() - INTERVAL 26 DAY),
  (5,  1, 1, 'Node.js Basics',          'Modules, npm, event loop.',                          'PROGRAMMING', 5, 'COMPLETED', 100, 15, 'MEDIUM', NULL, NOW() - INTERVAL 25 DAY),
  (6,  1, 1, 'Express.js',              'Routing, middleware, error handling.',              'PROGRAMMING', 6, 'COMPLETED', 100, 12, 'MEDIUM', NULL, NOW() - INTERVAL 24 DAY),
  (7,  1, 1, 'REST APIs',               'Design, status codes, auth patterns.',              'PROGRAMMING', 7, 'COMPLETED', 100, 12, 'MEDIUM', NULL, NOW() - INTERVAL 23 DAY),
  (8,  1, 1, 'SQL Fundamentals',        'CRUD, joins, indexes.',                              'CORE_CS', 8, 'COMPLETED', 100, 15, 'MEDIUM', 9,  NOW() - INTERVAL 22 DAY),
  (9,  1, 1, 'Database Design',         'Normalization, ER models, transactions.',           'CORE_CS', 9, 'COMPLETED', 100, 15, 'MEDIUM', 6,  NOW() - INTERVAL 21 DAY),
  (10, 1, 1, 'Authentication & Security','JWT, sessions, OWASP basics.',                     'CORE_CS', 10, 'COMPLETED', 100, 12, 'MEDIUM', NULL, NOW() - INTERVAL 20 DAY),
  (11, 1, 1, 'React Basics',            'Components, props, state, hooks.',                  'PROGRAMMING', 11, 'COMPLETED', 100, 20, 'MEDIUM', NULL, NOW() - INTERVAL 19 DAY),
  (12, 1, 1, 'State Management',        'Context, reducers, data flow.',                     'PROGRAMMING', 12, 'COMPLETED', 100, 15, 'MEDIUM', NULL, NOW() - INTERVAL 18 DAY),
  (13, 1, 1, 'Advanced DSA',            'Trees, graphs, DP, problem solving.',               'DSA', 13, 'IN_PROGRESS', 20, 30, 'HARD',  NULL, NOW() - INTERVAL 17 DAY),
  (14, 1, 1, 'System Design Basics',    'Scaling, caching, load balancing.',                 'CORE_CS', 14, 'PENDING', 0, 25, 'HARD',  NULL, NOW() - INTERVAL 16 DAY),
  (15, 1, 1, 'Testing Fundamentals',    'Unit, integration, E2E testing.',                   'CORE_CS', 15, 'PENDING', 0, 12, 'MEDIUM', NULL, NOW() - INTERVAL 15 DAY),
  (16, 1, 1, 'CI/CD Pipelines',         'Build, test, deploy automation.',                   'PROJECT', 16, 'PENDING', 0, 12, 'MEDIUM', NULL, NOW() - INTERVAL 14 DAY),
  (17, 1, 1, 'Docker & Containers',     'Images, containers, docker-compose.',               'PROJECT', 17, 'PENDING', 0, 15, 'MEDIUM', NULL, NOW() - INTERVAL 13 DAY),
  (18, 1, 1, 'Kubernetes Basics',       'Pods, deployments, services.',                      'PROJECT', 18, 'PENDING', 0, 20, 'HARD',  NULL, NOW() - INTERVAL 12 DAY),
  (19, 1, 1, 'Cloud Deployment (AWS)',  'EC2, S3, Lambda, RDS.',                             'PROJECT', 19, 'PENDING', 0, 20, 'HARD',  NULL, NOW() - INTERVAL 11 DAY),
  (20, 1, 1, 'Caching & Message Queues','Redis, Kafka, queue patterns.',                     'CORE_CS', 20, 'PENDING', 0, 15, 'MEDIUM', NULL, NOW() - INTERVAL 10 DAY),
  (21, 1, 1, 'Microservices Architecture','Service boundaries, API gateways.',               'PROJECT', 21, 'PENDING', 0, 20, 'HARD',  NULL, NOW() - INTERVAL 9 DAY),
  (22, 1, 1, 'Performance Optimization','Profiling, latency, throughput.',                   'CORE_CS', 22, 'PENDING', 0, 15, 'MEDIUM', NULL, NOW() - INTERVAL 8 DAY),
  (23, 1, 1, 'Security Best Practices', 'OWASP Top 10, secure coding.',                      'CORE_CS', 23, 'PENDING', 0, 12, 'MEDIUM', NULL, NOW() - INTERVAL 7 DAY),
  (24, 1, 1, 'Behavioral Interview Prep','STAR stories, resume walkthrough.',                'INTERVIEW', 24, 'PENDING', 0, 8,  'EASY',   NULL, NOW() - INTERVAL 6 DAY),
  (25, 1, 1, 'System Design Interviews','Whiteboard design, trade-offs.',                    'INTERVIEW', 25, 'PENDING', 0, 20, 'HARD',  NULL, NOW() - INTERVAL 5 DAY),
  (26, 2, 2, 'Python Fundamentals',     'Syntax, functions, OOP in Python.',                 'PROGRAMMING', 1, 'COMPLETED', 100, 15, 'EASY',   NULL, NOW() - INTERVAL 9 DAY),
  (27, 2, 2, 'NumPy',                   'Arrays, vectorized operations.',                    'PROGRAMMING', 2, 'COMPLETED', 100, 10, 'MEDIUM', NULL, NOW() - INTERVAL 8 DAY),
  (28, 2, 2, 'Pandas',                  'DataFrames, cleaning, groupby.',                    'PROGRAMMING', 3, 'COMPLETED', 100, 12, 'MEDIUM', NULL, NOW() - INTERVAL 7 DAY),
  (29, 2, 2, 'Data Visualization',      'Matplotlib, seaborn, dashboards.',                  'PROGRAMMING', 4, 'COMPLETED', 100, 10, 'MEDIUM', NULL, NOW() - INTERVAL 6 DAY),
  (30, 2, 2, 'Statistics for DS',       'Descriptive stats, probability, hypothesis tests.', 'FOUNDATION', 5, 'IN_PROGRESS', 20, 20, 'HARD',  NULL, NOW() - INTERVAL 5 DAY),
  (31, 2, 2, 'Machine Learning Basics', 'Supervised/unsupervised, scikit-learn.',            'PROGRAMMING', 6, 'PENDING', 0, 25, 'HARD',  NULL, NOW() - INTERVAL 4 DAY),
  (32, 2, 2, 'SQL for Data Science',    'Joins, window functions, analytics.',               'CORE_CS', 7, 'PENDING', 0, 12, 'MEDIUM', 9,  NOW() - INTERVAL 3 DAY),
  (33, 2, 2, 'Feature Engineering',     'Encoding, scaling, selection.',                     'PROJECT', 8, 'PENDING', 0, 15, 'MEDIUM', NULL, NOW() - INTERVAL 2 DAY),
  (34, 2, 2, 'Model Evaluation',        'Metrics, cross-validation, overfitting.',           'CORE_CS', 9, 'PENDING', 0, 12, 'MEDIUM', NULL, NOW() - INTERVAL 1 DAY),
  (35, 2, 2, 'Capstone Project',        'End-to-end DS project with portfolio write-up.',    'PROJECT', 10, 'PENDING', 0, 30, 'HARD',  NULL, NOW());

-- Roadmap achievements (unlocked dynamically by RoadmapService)
INSERT INTO achievements (id, code, title, description, icon) VALUES
  (10, 'FIRST_ROADMAP_MILESTONE', 'First Roadmap Milestone', 'Completed your first roadmap milestone.', '🚩'),
  (11, 'ROADMAP_25_PERCENT',      'Roadmap 25% Complete',   'Completed 25% of your active roadmap.', '⛰️'),
  (12, 'ROADMAP_50_PERCENT',      'Roadmap 50% Complete',   'Completed half of your active roadmap.', '🏔️'),
  (13, 'ROADMAP_75_PERCENT',      'Roadmap 75% Complete',   'Completed 75% of your active roadmap.', '🏆'),
  (14, 'ROADMAP_COMPLETED',       'Roadmap Completed',      'Finished your entire roadmap. Job ready!', '🎓');

-- Part 6: coding arena achievements (unlocked dynamically by AchievementService.evaluateCoding)
INSERT INTO achievements (id, code, title, description, icon) VALUES
  (15, 'FIRST_PROBLEM_SOLVED',   'First Problem Solved',  'Solved your first coding problem in the arena.', '🏅'),
  (16, '10_PROBLEMS_SOLVED',     '10 Problems Solved',    'Solved 10 coding problems in the arena.', '🥉'),
  (17, '50_PROBLEMS_SOLVED',     '50 Problems Solved',    'Solved 50 coding problems in the arena.', '🥈'),
  (18, '100_PROBLEMS_SOLVED',    '100 Problems Solved',   'Solved 100 coding problems in the arena.', '🥇'),
  (19, 'FIRST_MEDIUM_SOLVED',    'First Medium Solved',   'Solved your first Medium coding problem.', '⭐'),
  (20, 'FIRST_HARD_SOLVED',      'First Hard Solved',     'Solved your first Hard coding problem.', '🔥'),
  (21, '7_DAY_CODING_STREAK',    '7-Day Coding Streak',   'Kept a 7-day coding streak.', '📅'),
  (22, '30_DAY_CODING_STREAK',   '30-Day Coding Streak',  'Kept a 30-day coding streak.', '🗓️');

-- ---------------------------------------------------------------------
-- Resumes + placement (Part 3 + Part 7 reshape)
-- ---------------------------------------------------------------------
INSERT INTO resumes (id, user_id, title, full_name, email, phone, location, summary, career_objective, github_url, linkedin_url, portfolio_url, file_name, is_active, status, score, ats_score, analyzed_at, created_at, updated_at) VALUES
  (1, 1, 'Software Developer Resume', 'Student A', 'a@student.com', '+919810000001', 'Kolkata, India',
   'Final-year CSE student with hands-on experience building full-stack Java applications, REST APIs and database-driven systems. Strong foundation in data structures, algorithms and object-oriented design.',
   'Seeking a Software Developer role where I can apply my Java, Spring Boot and SQL skills to build reliable, scalable products.',
   'https://github.com/studenta', 'https://linkedin.com/in/studenta', 'https://studenta.dev',
   'Student_A_Resume.pdf', 1, 'ANALYZED', 82, 78, NOW() - INTERVAL 4 DAY, NOW() - INTERVAL 4 DAY, NOW() - INTERVAL 4 DAY);

INSERT INTO resume_education (id, resume_id, institution, degree, field_of_study, start_date, end_date, grade, description, display_order) VALUES
  (1, 1, 'Adamas University', 'B.Tech', 'Computer Science & Engineering', '2024-01-01', '2028-06-30', '8.7 CGPA', 'Core coursework: DBMS, Java, Data Structures & Algorithms, Operating Systems.', 0);

INSERT INTO resume_experience (id, resume_id, company, role, location, start_date, end_date, currently_working, description, display_order) VALUES
  (1, 1, 'Campus Dev Club', 'Full Stack Developer Intern', 'Kolkata, India', '2026-05-01', NULL, 1,
   'Built and deployed the club portal using Java, Spring Boot and MySQL.\nReduced API response time by 30% through query optimization and caching.', 0);

INSERT INTO resume_projects (id, resume_id, name, description, technologies, github_url, live_url, start_date, end_date, display_order) VALUES
  (1, 1, 'StudentOS-AI', 'Learning platform with personalized roadmaps, classroom progress and a coding arena. Handles JWT auth, XP gamification and leaderboards.',
   JSON_ARRAY('Java', 'Spring Boot', 'MySQL', 'REST API'), 'https://github.com/studenta/studentos-ai', 'https://studentos.example.com', '2026-01-01', NULL, 0),
  (2, 1, 'Expense Tracker', 'Expense management application with automated categorization and monthly reports.',
   JSON_ARRAY('Java', 'Spring Boot', 'SQL'), 'https://github.com/studenta/expense-tracker', NULL, '2025-06-01', '2025-12-01', 1);

INSERT INTO resume_skills (id, resume_id, skill_name, category, proficiency, display_order) VALUES
  (1, 1, 'Java', 'PROGRAMMING', 85, 0),
  (2, 1, 'Python', 'PROGRAMMING', 70, 1),
  (3, 1, 'SQL', 'DATABASE', 80, 2),
  (4, 1, 'Spring Boot', 'FRAMEWORK', 75, 3),
  (5, 1, 'MySQL', 'DATABASE', 80, 4),
  (6, 1, 'Git', 'TOOLS', 70, 5),
  (7, 1, 'REST API', 'FRAMEWORK', 75, 6);

INSERT INTO resume_certifications (id, resume_id, name, issuer, issue_date, credential_url, description, display_order) VALUES
  (1, 1, 'Java Programming Masterclass', 'Udemy', '2025-08-15', 'https://udemy.com/certificate/java', 'Complete Java SE 17 course covering OOP, collections, concurrency.', 0);

INSERT INTO resume_achievements (id, resume_id, title, description, date, display_order) VALUES
  (1, 1, '2nd Place Hackathon', 'Won second place at the university hackathon with a health-monitoring IoT prototype.', '2025-11-10', 0);

INSERT INTO placement_readiness (id, user_id, overall, dsa, core_cs, resume_score, interview, communication) VALUES
  (1, 1, 67, 72, 65, 78, 55, 60),
  (2, 2, 42, 40, 45, 35, 40, 50);

-- ---------------------------------------------------------------------
-- Achievements (definitions) + unlocks.
-- FIRST_CLASSROOM_TOPIC is intentionally NOT pre-unlocked: it is awarded
-- dynamically by AchievementService on the first classroom completion.
-- ---------------------------------------------------------------------
INSERT INTO achievements (id, code, title, description, icon) VALUES
  (1, 'FIRST_PROBLEM',   'First Problem Solved', 'Solved your first coding problem on the platform.', '🎯'),
  (2, 'AI_IDENTITY',     'AI Identity Created',  'Completed your AI profile to unlock personalized insights.', '🤖'),
  (3, 'TEN_PROBLEMS',    '10 Problems Solved',   'Reached 10 solved coding problems.', '⚡'),
  (4, 'RESUME_ANALYZED', 'Resume Analyzed',      'Uploaded and analyzed your first resume.', '📄'),
  (5, 'ROADMAP_STARTED', 'Roadmap Started',      'Started your personalized learning roadmap.', '🗺️'),
  (6, 'MOCK_INTERVIEW',  'First Mock Interview', 'Completed your first AI mock interview.', '🎤'),
  (7, 'PROFILE_COMPLETE', 'Profile Complete',    'Filled in every section of your AI profile.', '✅'),
  (8, 'STREAK_7',        '7-Day Streak',         'Kept a 7-day coding streak.', '🔥'),
  (9, 'FIRST_CLASSROOM_TOPIC', 'First Classroom Topic', 'Completed your first classroom topic.', '📚');

INSERT INTO user_achievements (id, user_id, achievement_id, unlocked_at) VALUES
  (1, 1, 1, NOW() - INTERVAL 30 DAY),
  (2, 1, 2, NOW() - INTERVAL 30 DAY),
  (3, 1, 3, NOW() - INTERVAL 15 DAY),
  (4, 1, 4, NOW() - INTERVAL 4 DAY),
  (5, 2, 1, NOW() - INTERVAL 9 DAY),
  (6, 2, 3, NOW() - INTERVAL 4 DAY);

-- ---------------------------------------------------------------------
-- Activity feed (A: 6, B: 3)
-- ---------------------------------------------------------------------
INSERT INTO activities (id, user_id, activity_type, description, reference_id, created_at) VALUES
  (1, 1, 'CODING_SOLVED', 'Solved "Two Sum" (Easy)', 1, NOW() - INTERVAL 2 HOUR),
  (2, 1, 'ROADMAP',       'Completed milestone "State Management"', 12, NOW() - INTERVAL 6 HOUR),
  (3, 1, 'RESUME',        'Uploaded resume "Student_A_Resume.pdf"', 1, NOW() - INTERVAL 1 DAY),
  (4, 1, 'CODING_STREAK', 'Reached a 7-day coding streak', NULL, NOW() - INTERVAL 2 DAY),
  (5, 1, 'ACHIEVEMENT',   'Unlocked "10 Problems Solved"', 3, NOW() - INTERVAL 15 DAY),
  (6, 1, 'PLACEMENT',     'Placement readiness score updated to 67%', 1, NOW() - INTERVAL 4 DAY),
  (7, 2, 'CODING_SOLVED', 'Solved "Reverse Linked List" (Easy)', 51, NOW() - INTERVAL 1 DAY),
  (8, 2, 'ROADMAP',       'Started "Data Science Roadmap"', 2, NOW() - INTERVAL 2 DAY),
  (9, 2, 'CODING_STREAK', 'Reached a 2-day coding streak', NULL, NOW() - INTERVAL 3 DAY);
