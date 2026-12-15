package org.nlogo.verifier

import java.io.{ File, InputStream }
import java.nio.file.{ Files, Path }
import java.util.zip.ZipFile

import org.nlogo.api.PackageVerifier
import org.nlogo.headless.HeadlessWorkspace

import scala.util.{ Failure, Success }

object Verifier {
  def main(args: Array[String]): Unit = {
    val root: Path = Files.createTempDirectory("nl-pv-")
    val unzipped: Path = root.resolve(args(0))

    Thread.currentThread.setUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler {
      override def uncaughtException(thread: Thread, ex: Throwable): Unit = {
        deleteRecursive(root.toFile)

        System.err.println(ex)
        System.exit(1)
      }
    })

    val zip = new ZipFile(args(1))

    zip.entries.asIterator.forEachRemaining { entry =>
      if (!entry.isDirectory) {
        val stream: InputStream = zip.getInputStream(entry)

        val dest: Path = unzipped.resolve(entry.getName)

        Files.createDirectories(dest.getParent)
        Files.write(dest, stream.readAllBytes)

        stream.close()
      }
    }

    zip.close()

    new File(args(0)).delete()

    PackageVerifier.verify(unzipped, HeadlessWorkspace.newInstance.getCompilationEnvironment) match {
      case Success(_) =>
        val lock: Path = unzipped.resolve("lockfile.json")

        if (Files.isRegularFile(lock)) {
          println(Files.readString(lock))
        } else {
          System.err.println("""|Package is not formatted correctly. Make sure to run the verification and bundling
                                |process in NetLogo Desktop before submitting the package."""
                               .stripMargin.replace("\n", " "))
        }

      case Failure(ex) =>
        System.err.println(ex.getMessage)
    }

    deleteRecursive(root.toFile)

    System.exit(0)
  }

  private def deleteRecursive(file: File): Unit = {
    if (file.isDirectory)
      Option(file.listFiles).foreach(_.foreach(deleteRecursive))

    file.delete()
  }
}
