import sbt.*
import devoops.DevOopsGitHubPlugin.autoImport.*
import just.semver.SemVer
import extras.scala.io.syntax.color._

object ProjectInfo {

  object docsTools {

    object CmdRun {
      import sys.process._

      def runAndCapture(command: Seq[String]): (Int, String, String) = {
        val out      = new StringBuilder
        val err      = new StringBuilder
        val exitCode =
          Process(command).!(
            ProcessLogger(
              (o: String) => out.append(o).append('\n'),
              (e: String) => err.append(e).append('\n'),
            )
          )
        (exitCode, out.result().trim, err.result().trim)
      }

      def fail(prefix: String, step: String, command: Seq[String], out: String, err: String)(
        log: String => Unit
      ): Nothing = {
        val cmdString = command.mkString(" ")
        val details   =
          if (err.nonEmpty) err
          else if (out.nonEmpty) out
          else "(no output)"
        log(s">> [$prefix][$step] Command failed: `$cmdString`\n$details".red)
        throw new MessageOnlyException(s"$step failed: $cmdString\n$details")
      }
    }

    def getTheLatestTaggedVersion(logger: => String => Unit): String = {
      val (ghVersionExit, ghVersionOut, ghVersionErr) = CmdRun.runAndCapture(Seq("gh", "--version"))
      if (ghVersionExit != 0)
        CmdRun.fail(
          "getTheLatestTaggedVersion",
          "gh --version",
          Seq("gh", "--version"),
          ghVersionOut,
          ghVersionErr,
        )(logger)

      val (ghAuthExit, ghAuthOut, ghAuthErr) =
        CmdRun.runAndCapture(Seq("gh", "auth", "status", "-h", "github.com"))
      if (ghAuthExit != 0)
        CmdRun.fail(
          "getTheLatestTaggedVersion",
          "gh auth status",
          Seq("gh", "auth", "status", "-h", "github.com"),
          ghAuthOut,
          ghAuthErr,
        )(logger)

      val repo = s"${props.GitHubUsername}/${props.CodeRepoName}"

      val tagNameCmd =
        Seq("gh", "release", "view", "-R", repo, "--json", "tagName", "-q", ".tagName")

      val (tagExit, tagOut, tagErr) = CmdRun.runAndCapture(tagNameCmd)
      if (tagExit != 0)
        CmdRun.fail("getTheLatestTaggedVersion", "gh release view", tagNameCmd, tagOut, tagErr)(logger)

      val tagName = tagOut.trim
      if (tagName.isEmpty)
        CmdRun.fail(
          "getTheLatestTaggedVersion",
          "gh release view (empty tagName)",
          tagNameCmd,
          tagOut,
          tagErr,
        )(logger)

      if (!tagName.startsWith("v")) {
        logger(s">> [getTheLatestTaggedVersion] Expected tagName to start with 'v' but got: $tagName".red)
        throw new MessageOnlyException(s"Expected tagName to start with 'v' but got: $tagName")
      }

      val versionWithoutV = tagName.stripPrefix("v")
      SemVer.parse(versionWithoutV) match {
        case Right(v) => v.render
        case Left(parseError) =>
          logger(s">> [getTheLatestTaggedVersion] Invalid SemVer from tagName ($tagName): ${parseError.toString}".red)
          throw new MessageOnlyException(s"Invalid SemVer from tagName ($tagName): ${parseError.toString}")
      }
    }

    def writeLatestVersion(websiteDir: File, latestVersion: String)(implicit logger: Logger): Unit = {
      val latestVersionFile = websiteDir / "latestVersion.json"
      val latestVersionJson = raw"""{"version":"$latestVersion"}"""

      val websiteDirRelativePath =
        s"${latestVersionFile.getParentFile.getParentFile.getName.cyan}/${latestVersionFile.getParentFile.getName.yellow}"
      logger.info(
        s""">> Writing ${"the latest version".blue} to $websiteDirRelativePath/${latestVersionFile.getName.green}.
           |>> Content: ${latestVersionJson.blue}
           |""".stripMargin
      )
      IO.write(latestVersionFile, latestVersionJson)
    }

    def createMdocVariables(latestVersion: String): Map[String, String] =
      Map(
        "VERSION" -> latestVersion
      )

    def writeReleases(websiteDir: File)(implicit logger: Logger): Unit = {
      val (ghVersionExit, ghVersionOut, ghVersionErr) = CmdRun.runAndCapture(Seq("gh", "--version"))
      if (ghVersionExit != 0)
        CmdRun.fail("writeReleases", "gh --version", Seq("gh", "--version"), ghVersionOut, ghVersionErr)(
          logger.error(_)
        )

      val (ghAuthExit, ghAuthOut, ghAuthErr) =
        CmdRun.runAndCapture(Seq("gh", "auth", "status", "-h", "github.com"))
      if (ghAuthExit != 0)
        CmdRun.fail(
          "writeReleases",
          "gh auth status",
          Seq("gh", "auth", "status", "-h", "github.com"),
          ghAuthOut,
          ghAuthErr,
        )(logger.error(_))

      val repo = s"${props.GitHubUsername}/${props.CodeRepoName}"

      /* One line for each non-draft release: tag name, TAB, then the release as a compact JSON object. */
      val releaseLineJq =
        """.[] | select(.draft | not) | "\(.tag_name)\t\({tagName: .tag_name, name: .name, publishedAt: .published_at, htmlUrl: .html_url, prerelease: .prerelease, body: (.body // "")} | tojson)""""

      val ghReleasesCmd =
        Seq(
          "gh",
          "api",
          "-H",
          "Accept: application/vnd.github+json",
          s"/repos/$repo/releases",
          "--paginate",
          "-q",
          releaseLineJq,
        )

      val (releasesExit, releasesOut, releasesErr) = CmdRun.runAndCapture(ghReleasesCmd)
      if (releasesExit != 0)
        CmdRun.fail("writeReleases", "gh api releases", ghReleasesCmd, releasesOut, releasesErr)(logger.error(_))

      val releases = releasesOut
        .split("\n")
        .map(_.trim)
        .filter(_.nonEmpty)
        .toList
        .flatMap { line =>
          val (tagName, releaseJson) = line.splitAt(line.indexOf('\t'))
          val semVer                 =
            if (tagName.startsWith("v")) SemVer.parse(tagName.stripPrefix("v")).toOption
            else None
          semVer match {
            case Some(v) =>
              List(v -> releaseJson.drop(1))
            case None =>
              logger.warn(s">> [writeReleases] Skip the release with an invalid tag name: ${tagName.yellow}")
              List.empty
          }
        }
        .sortBy(_._1)(using Ordering[SemVer].reverse)
        .map(_._2)

      val releasesFile = websiteDir / "releases.json"
      val releasesJson =
        if (releases.isEmpty) "[]"
        else releases.mkString("[\n", ",\n", "\n]")

      val websiteDirRelativePath =
        s"${releasesFile.getParentFile.getParentFile.getName.cyan}/${releasesFile.getParentFile.getName.yellow}"
      logger.info(
        s""">> Writing ${releases.length.toString.blue} ${"releases".blue} to $websiteDirRelativePath/${releasesFile.getName.green}."""
      )
      IO.write(releasesFile, releasesJson)
    }

    def writeNoReleases(websiteDir: File)(implicit logger: Logger): Unit = {
      val releasesFile = websiteDir / "releases.json"

      logger.info(
        s""">> Writing ${"empty release data".blue} (${"no release".yellow}) to ${releasesFile.getName.green}."""
      )
      IO.write(releasesFile, "[]")
    }
  }

  object props {

    private val gitHubRepo = findRepoOrgAndName

    val Org = "io.kevinlee"

    val ProjectScalaVersion       = "3.10.1"

    val GitHubUsername = gitHubRepo.fold("kevin-lee")(_.orgToString)
    val ProjectName    = gitHubRepo.fold("sbt-github-pages-docs")(_.nameToString)
    val CodeRepoName   = ProjectName.stripSuffix("-docs")

  }

  object libs {}
}
