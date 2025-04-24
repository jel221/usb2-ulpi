val chiselVersion = "5.1.0"

lazy val blindDataRecovery = (project in file("."))
  .settings(
    name := "blind_data_recovery",
    scalaVersion := "2.13.10",

    libraryDependencies ++= Seq(
      "org.chipsalliance" %% "chisel" % chiselVersion,
      "edu.berkeley.cs" %% "chiseltest" % "5.0.2" % Test,
      "org.scalatest" %% "scalatest" % "3.2.9" % Test
    ),

    // Include src/tests for test sources
    unmanagedSourceDirectories in Test += baseDirectory.value / "src" / "tests",

    scalacOptions ++= Seq(
      "-deprecation",
      "-feature",
      "-Xcheckinit",
      "-Ymacro-annotations"
    ),

    addCompilerPlugin("org.chipsalliance" % "chisel-plugin" % chiselVersion cross CrossVersion.full)
  )
