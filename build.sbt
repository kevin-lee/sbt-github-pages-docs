import ProjectInfo.*

import extras.scala.io.syntax.color._

lazy val docsWriteReleases =
  taskKey[Unit]("Write the GitHub releases of the code repo to website/releases.json for the Release Notes page.")

ThisBuild / organization := props.Org
ThisBuild / scalaVersion := props.ProjectScalaVersion
ThisBuild / developers   := List(
  Developer(
    props.GitHubUsername,
    "Kevin Lee",
    "kevin.code@kevinlee.io",
    uri(s"https://github.com/${props.GitHubUsername}")
  )
)

ThisBuild / homepage := uri(s"https://github.com/${props.GitHubUsername}/${props.ProjectName}").some

ThisBuild / scmInfo := ScmInfo(
  uri(s"https://github.com/${props.GitHubUsername}/${props.ProjectName}"),
  s"git@github.com:${props.GitHubUsername}/${props.ProjectName}.git",
).some

ThisBuild / startYear := 2020.some

lazy val docs = (project in file("docs-gen-tmp/docs"))
  .enablePlugins(MdocPlugin, DocusaurPlugin)
  .settings(
    name        := props.ProjectName,
    description := "Doc site for sbt plugin to publish GitHub Pages",

    /* Publish { */
    licenses          := List("MIT" -> uri("http://opensource.org/licenses/MIT")),
    /* } Publish */

    /* Docs { */
    mdocIn      := file("docs"),
    mdocOut     := file("generated-docs/docs"),
    cleanFiles  += file("generated-docs/docs"),
    mdocVariables := {
      val logger        = sLog.value
      val latestVersion = docsTools.getTheLatestTaggedVersion(logger.error(_))
      logger.info(s">> The latest version of ${props.CodeRepoName.blue} is ${latestVersion.green}.")
      docsTools.createMdocVariables(latestVersion)
    },
    mdoc := {
      implicit val logger: Logger = sLog.value
      /* mdoc runs before the Docusaurus build, and the docs label needs website/latestVersion.json. */
      docsTools.writeLatestVersion(docusaurDir.value, mdocVariables.value("VERSION"))
      mdoc.evaluated
    },

    docusaurDir      := (ThisBuild / baseDirectory).value / "website",
    docusaurBuildDir := docusaurDir.value / "build",

    /* sbt 2 caches task results by default, and a cached run does not write website/releases.json. */
    docsWriteReleases := Def.uncached {
      implicit val logger: Logger = streams.value.log
      val websiteDir = docusaurDir.value
      val envVarCi   = sys.env.get("CI")
      val ciResult   = s"The env var ${"CI".blue} is ${envVarCi.fold("not found".red)(ci => s"set to ${ci.green}")}"
      envVarCi match {
        case Some("true") =>
          logger.info(s">> ${ciResult.yellow} so ${"run".green} `${"writeReleases".blue}`.")
          docsTools.writeReleases(websiteDir)
        case Some(_) | None =>
          logger.info(
            s">> ${ciResult.yellow} so it will ${"not run".red} `${"writeReleases".cyan}`, and it writes ${"empty release data".cyan} (${"no release".yellow})."
          )
          docsTools.writeNoReleases(websiteDir)
      }
    },
    docusaurBuild := docusaurBuild.dependsOn(docsWriteReleases).value,
    /* } Docs */
  )
  .settings(noPublish)
