
ThisBuild / organization := props.Org
ThisBuild / scalaVersion := props.ProjectScalaVersion
ThisBuild / developers   := List(
  Developer(
    props.GitHubUsername,
    "Kevin Lee",
    "kevin.code@kevinlee.io",
    url(s"https://github.com/${props.GitHubUsername}")
  )
)

ThisBuild / homepage := url(s"https://github.com/${props.GitHubUsername}/${props.ProjectName}").some

ThisBuild / scmInfo := ScmInfo(
  url(s"https://github.com/${props.GitHubUsername}/${props.ProjectName}"),
  s"git@github.com:${props.GitHubUsername}/${props.ProjectName}.git",
).some

ThisBuild / startYear := 2020.some

lazy val root = (project in file("."))
  .enablePlugins(DocusaurPlugin)
  .settings(
    name        := props.ProjectName,
    description := "Doc site for sbt plugin to publish GitHub Pages",

    /* Publish { */
    licenses          := List("MIT" -> url("http://opensource.org/licenses/MIT")),
    /* } Publish */

    /* Docs { */
    docusaurDir      := (ThisBuild / baseDirectory).value / "website",
    docusaurBuildDir := docusaurDir.value / "build",
    /* } Docs */

  )

lazy val props =
  new {

    private val gitHubRepo = findRepoOrgAndName

    val Org = "io.kevinlee"

    val ProjectScalaVersion       = "2.12.20"

    val GitHubUsername = gitHubRepo.fold("kevin-lee")(_.orgToString)
    val ProjectName    = gitHubRepo.fold("sbt-github-pages-docs")(_.nameToString)

  }

lazy val libs = new {}
