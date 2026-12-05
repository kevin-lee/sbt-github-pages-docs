logLevel := sbt.Level.Warn

addSbtPlugin("com.github.sbt"  % "sbt-ci-release"  % "1.11.2")

addSbtPlugin("org.scalameta"   % "sbt-mdoc"        % "2.10.0")

addSbtPlugin("io.kevinlee"     % "sbt-docusaur"    % "0.22.0")

val sbtDevOops = "3.7.0"
addSbtPlugin("io.kevinlee" % "sbt-devoops-scala"     % sbtDevOops)
addSbtPlugin("io.kevinlee" % "sbt-devoops-sbt-extra" % sbtDevOops)
addSbtPlugin("io.kevinlee" % "sbt-devoops-github"    % sbtDevOops)
addSbtPlugin("io.kevinlee" % "sbt-devoops-starter"   % sbtDevOops)
