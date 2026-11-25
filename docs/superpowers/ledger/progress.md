# SDD ledger — plan: docs/superpowers/plans/2026-11-24-pro3-data-path.md

Ruling: Ledger lives in swe307_mert/docs/superpowers/ledger (no git repo until Task 5; .superpowers/sdd workspace scripts not usable) — commands run in user's WSL, results pasted into chat and recorded here by hand — cost if wrong: none, bookkeeping only.
Pre-flight: T3→T4/T6/T7 pos.expenses schema consistent; T6→T7 SparkSession bean; T5→T8 EmpRepository.findFirstByEnameIgnoreCase/DeptRepository; T7→T8 totalFor(int)->BigDecimal, recentFor(int,int)->List<ExpenseRow>; T8→T9 listAll/findEmpnoByName/view — no conflicts found.
Task 0: Ruling: Host-visible WSL RAM is 7.6Gi (<8GB) — ask user to check Windows RAM and raise .wslconfig before installing services — cost if wrong: OOM during demo.
Task 0: Ruling: psql not found in WSL though P2 used Postgres on localhost:5432 — Postgres location (Windows vs WSL) checked before Task 5; does not block Tasks 1-4.
Task 0: Ruling: No Spark installed (no spark-shell) — Task 4 installs Spark 3.5.3 fresh.
Task 0: Ruling: Java is GraalVM CE 22.3.0 (OpenJDK 17.0.5) — used as JAVA_HOME for all services; Spark 3.5 / Cassandra 5 support Java 17 — cost if wrong: switch to openjdk-17 via apt.
Task 0: systemd already enabled (PID 1 = systemd). HDFS not running at check time.
Task 1: Ruling: ZooKeeper dataDir and Kafka log.dirs moved from /tmp to ~/kafka-data — /tmp is cleaned at WSL boot under systemd, which would lose topics and cause InconsistentClusterIdException — cost if wrong: none.
Task 0: complete (WSL RAM 11Gi after .wslconfig; Java 17 GraalVM; Maven 3.9.12; systemd on)
Task 0: Ruling: Postgres 18 runs on Windows (service postgresql-x64-18), not in WSL — Spring Boot in WSL reaches it via localhost:5432 as in P2; Task 5 installs postgresql-client in WSL for psql — cost if wrong: use psql.exe from Windows instead.
Task 1: complete (zookeeper+kafka systemd active, jps shows QuorumPeerMain/Kafka, console producer→consumer "test" on SALES OK; topic list verified indirectly — rechecked in Task 2)
Task 2: Ruling: RED/GREEN split across user runs — impl staged in setup/02-pos-impl and applied by setup/02-pos-apply.sh after the user sees the failing test — cost if wrong: none.
Task 2: complete (user ran mvn test RED→apply→GREEN; live consumer on RESEARCH showed only dept-20 empnos)
Task 3: Ruling: cqlsh refuses system Python 3.14 — wrapper /usr/local/bin/cqlsh runs cqlsh.py with python3.13/3.12 (apt) or uv-managed 3.12, system python3 untouched — cost if wrong: cqlsh unusable, schema can be created via Spark connector instead.
Task 4: Ruling: date_time truncated to 26 chars before to_timestamp up front (plan listed it as contingency) — POS emits 9 fractional digits; Spark timestamps are microsecond — cost if wrong: none (sub-microsecond lost).
Task 4: Ruling: stream.scala wrapped in object P3Stream with explicit (DataFrame, Long) => Unit for foreachBatch — spark-shell -i interprets line by line (leading-dot chains break) and Scala 2.12 foreachBatch overload is ambiguous — cost if wrong: none.
Task 4: Ruling: stream runs with --master local[2] instead of Spark standalone master/worker — saves two JVMs on an 11Gi WSL; Spark is still installed per spec and UI is on :4040 — cost if wrong: instructor wants standalone cluster; switch to --master spark://localhost:7077 after start-all.sh.
Task 4: Ruling: user skipped waiting on slow Spark download (left running) — continue with Task 5 (no Spark needed); Task 4 Steps 3-5 and Task 3 cqlsh fix (03b) verification deferred until download finishes — cost if wrong: Task 6 also needs large Spark jars via Gradle, same slow link.
Task 5: Ruling: P3 built by selective copy of P2 (only HDFS/Image/App classes, gradle wrapper, nginx, static css) instead of copy-then-delete — device shell cannot delete — same end state as plan.
Task 5: Ruling: emp.mgr has no self-FK (plain integer) — avoids insert-order dependency; plan said "mgr int NULL" — cost if wrong: none.
Task 3: Ruling: cqlsh wrapper also sets PYTHONPATH to a dir holding only a symlink to the deb's cqlshlib (lives in system py3.14 dist-packages) — avoids exposing all 3.14 packages to py3.12 — cost if wrong: none.
Task 6: Finding (this session, 14:05 local): SparkSmokeTest RED with ExceptionInInitializerError <- "Could not deserialize ATN with version 3 (expected 4)": Spark 3.5 parser is built for antlr4-runtime 4.9.3, Hibernate 7 / Spring Data JPA bring 4.13.x. Spring Boot 3.5 fallback does NOT help (Hibernate 6.6 also uses 4.13).
Task 6: Proposed ruling (pending user confirmation of single active session): drop spring-boot-starter-data-jpa, use spring-boot-starter-jdbc (JdbcClient) with same repository method names (count, findById, findFirstByEnameIgnoreCase, findAll), force antlr4-runtime 4.9.3 — keeps Spring Boot 4 and approach A — cost if wrong: another library needing ANTLR 4.13 appears; none known in this dependency set.
Note: this session's P2→P3 copy (14:01 local) was refused for existing files; it only added src/main/resources/templates/index.html (P2 version, harmless until Task 9 rewrites it).
Task 4: complete (bad message "merhaba" on SALES did not stop the stream; after stream restart count unchanged — checkpoint works)
Task 5/6: Ruling: JPA replaced by spring-boot-starter-jdbc + JdbcClient repositories (same method names: count, findById, findFirstByEnameIgnoreCase, findAll; DeptRepository.findById) and antlr4-runtime forced to 4.9.3 — Spark 3.5 parser (ATN v3) vs Hibernate/Spring Data JPA ANTLR 4.13; SB 3.5 fallback has the same conflict — cost if wrong: a later dependency needing ANTLR 4.13 would break. RED observed: SparkSmokeTest ExceptionInInitializerError (ATN version 3).
Task 5/6: Ruling: continued in this session after user did not answer the parallel-session question and replied only with test results; files verified unchanged since the other session's last write (09:34Z / 10:43Z).
Task 7: Ruling: ExpenseRow.payment and totals set to scale 2 in the service — connector reads Cassandra decimal as decimal(38,18), tests compare BigDecimal with scale — cost if wrong: none.
Task 5: complete (user: ./gradlew test BUILD SUCCESSFUL after JDBC/ANTLR fix — EmpRepositoryTest 4 + SparkSmokeTest 1)
Task 6: complete (SparkSmokeTest green inside Spring Boot 4.1 with Jackson 2.15.2 pin, log4j-slf4j2-impl exclusion, antlr4-runtime 4.9.3, add-opens; no Spring Boot downgrade needed)
Task 7: complete (build/test-results: ExpenseServiceTest tests=4 failures=0 errors=0 at 11:24Z). Note: no .git in BIG_DATA_P3 — git init/commit steps were not run by user; to be done before final review.
Task 8/9: Ruling: staging generalized to setup/step.sh <task> red|green copying setup/<task>-<phase>/ trees into BIG_DATA_P3 — cost if wrong: none.
Task 9: Ruling: @WebMvcTest imported from org.springframework.boot.webmvc.test.autoconfigure (Spring Boot 4 modular package, per docs) — cost if wrong: compile error, swap to @SpringBootTest+@AutoConfigureMockMvc from the same package.
Task 8: complete (EmpServiceTest tests=7 failures=0 errors=0)
Task 9: complete (EmpControllerTest tests=5 failures=0; full suite 21/21: Smoke 1, EmpRepository 4, ExpenseService 4, EmpService 7, EmpController 5 at 11:41Z)
Note: still no .git in BIG_DATA_P3 after user's run — asked user to check git init output.
Task 10: Ruling: images.zip extracted with python3 -m zipfile (unzip may be missing) and checked against data.sql img names — cost if wrong: none.
Task 10: Ruling: start script checks Postgres on Windows via /dev/tcp localhost:5432 instead of systemctl postgresql — Postgres is a Windows service — cost if wrong: none.
Final review (opus subagent, files only — no git): Critical none.
Final: Ruling: reviewer Minor "kingPageRenders asserts 0.00 which 5,000.00 also contains" re-graded Important — it voids Review Focus 1 at controller level; fixed by asserting class="total">0.00<.
Final: fixed recent-expenses table never rendered with data (Important 1, test part) — added EmpControllerTest.scottPageShowsRecentExpenses (asserts total 310.90, #temporals date 25.11.2026 14:00:05, Tea/Food); pending user run.
Final: Important 1 (live rehearsal), 2 (hadoop-client 3.4.1 vs Spark's shaded 3.3.4 on classpath — check curl -I /images/scott.jpg), 3 (HDFS dirs possibly under /tmp) — verification steps added to user's Task 10 checklist; code changes only if they fail.
Final: minor (deferred): Cassandra down → employee page 500 (could degrade to Postgres+photo only).
Final: minor (deferred): stream.scala counts then writes each batch (reads Kafka twice; negligible at 1 msg/s).
Final: minor (deferred): if the stream query dies, spark-shell drops to scala> silently — presenter watches "batch N" lines.
Final: minor (deferred): blank search shows "" adlı çalışan bulunamadı instead of redirecting to /.
Final: minor (deferred): createTopics.sh uses $KAFKA_HOME while start-all-p3.sh hardcodes /usr/local/kafka.
Final: minor (deferred): README points to ../setup/05-db.sh outside the project.
Final: minor (deferred): no git repo / backup of working state.
Task 10: Finding: start-dfs.sh as hp fails ("Unable to write in /usr/local/hadoop/logs") — Hadoop installed per instructor under a separate owner (likely "hadoop").
Task 10: Ruling: scripts/hdfs-lib.sh runs HDFS start/stop/put as the owner of /usr/local/hadoop/logs via sudo -u, and checks HDFS health by ports 9000/9866 instead of jps (jps as hp cannot see another user's JVMs) — cost if wrong: if the owner's passwordless ssh is missing, start-dfs.sh fails and must be run manually as that user.
Task 10: Ruling: as_hdfs uses bash -c with explicit JAVA_HOME/HADOOP_HOME/PATH instead of bash -lc — hadoop user's .bashrc exports never run in non-interactive shells (hdfs: command not found) — cost if wrong: none.
Task 10: Step 2 partial — bootRun up (Tomcat + embedded Spark in one JVM OK), index lists 14 employees (screenshot), curl -I /images/scott.jpg → HTTP/1.1 200 (HDFS via hadoop user OK; reviewer Important 2 — two Hadoop versions — not a problem in practice). Pending: SCOTT/KING pages, search not-found, HDFS dirs not in /tmp, EmpControllerTest 6/6, free -h.
Task 10: complete (rehearsal: SCOTT page photo/JONES/3,000.00/–/RESEARCH, total 191,609.75 → 192,362.10 after refresh (+752.35 = the 4 new rows); KING manager empty, ACCOUNTING; "xyz" → bulunamadı; /images/scott.jpg 200; EmpControllerTest 6/6; namenode dir /home/hadoop/hadoopdata/hdfs/namenode (not /tmp); free -h used 8.0Gi / avail 3.6Gi, swap 0 with all services up)
Final: all Important findings resolved or verified live (1 rehearsal done + table test; 2 HDFS 200; 3 HDFS dirs not under /tmp). Plan complete.
