# Test-Lab5
## Структура проекта
```
Lab5/
├ .github/
│├ workflows/
││├ ci.yml
├ .gitignore
├ Java 2026. Лабораторная работа 5.pdf
├ LICENSE
├ README.md
├ parse_lib/
│├ pom.xml
│├ src/
││├ main/
│││├ java/
││││├ com/
│││││├ parser/
││││││├ Parser.java
││││││├ ParserSettings.java
││││││├ ParserWorker.java
││││││├ habr/
│││││││├ HabrParser.java
│││││││├ HabrSettings.java
││││││├ loaders/
│││││││├ HtmlLoader.java
│││││├ services/
││││││├ LoggerConfig.java
││││├ ru/
│││││├ habr/
││││││├ hibernate/
│││││││├ dto/
││││││││├ ParsedPublicationDto.java
│││││││├ entity/
││││││││├ Author.java
││││││││├ Category.java
││││││││├ Comment.java
││││││││├ Info.java
││││││││├ Publication.java
│││││││├ mapper/
││││││││├ PublicationMapper.java
│││││││├ parser/
││││││││├ HabrParser.java
││││││││├ MockHabrParser.java
││││││││├ RealHabrParser.java
│││││││├ repository/
││││││││├ AuthorRepository.java
││││││││├ BaseRepository.java
││││││││├ CategoryRepository.java
││││││││├ CommentRepository.java
││││││││├ PublicationRepository.java
│││││││├ service/
││││││││├ DatabaseBootstrap.java
││││││││├ DurationParser.java
││││││││├ HabrSyncRunner.java
││││││││├ HabrSyncService.java
│││││├ lab5/
││││││├ Main.java
│││├ resources/
││││├ hibernate-hsqldb.cfg.xml
││││├ hibernate.cfg.xml
││├ test/
│││├ java/
││││├ ru/
│││││├ habr/
││││││├ hibernate/
│││││││├ integration/
││││││││├ HabrSyncIntegrationTest.java
││││││││├ README.md
│││││││├ mapper/
││││││││├ PublicationMapperTest.java
││││││││├ README.md
│││││││├ parser/
││││││││├ ParserTest.java
││││││││├ README.md
││││││││├ ResourceHtmlLoader.java
│││││││├ service/
││││││││├ HabrSyncRunnerTest.java
││││││││├ HabrSyncServiceTest.java
││││││││├ README.md
│││├ resources/
││││├ habr/
│││││├ articles.html
│││││├ author.html
│││││├ comments.html
││││├ hibernate.cfg.xml
├ parser_errors.log
├ parser_errors.log.1
├ parser_info.log
├ parser_info.log.1
```
## Оценка покрытия
```
=== JaCoCo Coverage ===
Instructions: 82.86% (1412/1704)
Branches:     59.43% (63/106)
Lines:        81.00% (358/442)
Methods:      78.12% (75/96)
```