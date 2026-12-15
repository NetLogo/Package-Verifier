import java.nio.file.{ Files, Path, Paths, StandardCopyOption }

import sbt.complete.DefaultParsers.spaceDelimited

name := "verifier"
version := "0.1.0"
isSnapshot := true

scalaVersion := "3.7.0"
scalacOptions ++= Seq("-deprecation", "-unchecked", "-feature", "-release", "21", "-Xfatal-warnings", "-Wunused:linted")

Compile / scalaSource := baseDirectory.value / "src" / "main"

resolvers += "netlogo" at "https://dl.cloudsmith.io/public/netlogo/netlogo/maven/"

libraryDependencies ++= Seq(
  "org.nlogo" % "netlogo" % "7.1.0-alpha1-d3aa947"
    exclude("org.jogamp.jogl",    "jogl-all")
    exclude("org.jogamp.gluegen", "gluegen-rt")
)

val packageTo = inputKey[Unit]("Package the .jar file and copy it to the specified location")

packageTo := {
  val dest: Path = Paths.get(spaceDelimited("<arg>").parsed.head)
  val target: Path = (Compile / packageBin).value.toPath

  Files.copy(target, dest.resolve(target.getFileName), StandardCopyOption.REPLACE_EXISTING)

  (Compile / dependencyClasspath).value.foreach { file =>
    Files.copy(file.data.toPath, dest.resolve(file.data.getName), StandardCopyOption.REPLACE_EXISTING)
  }
}
