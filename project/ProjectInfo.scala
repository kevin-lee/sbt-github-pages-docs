import sbt.*
import devoops.DevOopsGitHubPlugin.autoImport.*

object ProjectInfo {

  object props {

    private val gitHubRepo = findRepoOrgAndName

    val Org = "io.kevinlee"

    val ProjectScalaVersion       = "2.12.20"

    val GitHubUsername = gitHubRepo.fold("kevin-lee")(_.orgToString)
    val ProjectName    = gitHubRepo.fold("sbt-github-pages-docs")(_.nameToString)

  }

  object libs {}
}
