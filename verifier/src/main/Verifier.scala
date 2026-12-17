package org.nlogo.verifier

import java.io.{ File, InputStream }
import java.nio.file.{ Files, Path, Paths }
import java.util.zip.ZipFile

import org.nlogo.api.{ PackageVerifier, VerifyException, VerifyResult }
import org.nlogo.headless.HeadlessWorkspace

import scala.util.{ Failure, Success, Try }

object Verifier {
  def main(args: Array[String]): Unit = {
    val root: Path = Files.createTempDirectory("nl-pv-")
    val unzipped: Path = root.resolve(args(0))

    Thread.currentThread.setUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler {
      override def uncaughtException(thread: Thread, ex: Throwable): Unit = {
        deleteRecursive(root.toFile)

        error(ex, args(2))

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

    val result: Try[VerifyResult] =
      PackageVerifier.verify(unzipped, HeadlessWorkspace.newInstance.getCompilationEnvironment)

    deleteRecursive(root.toFile)

    result match {
      case Success(VerifyResult(lock, _)) =>
        println(lock)

        System.exit(0)

      case Failure(ex: VerifyException) =>
        error(ex, args(2))

        System.exit(0)

      case Failure(ex) =>
        error(ex, args(2))

        System.exit(1)
    }
  }

  private def deleteRecursive(file: File): Unit = {
    if (file.isDirectory)
      Option(file.listFiles).foreach(_.foreach(deleteRecursive))

    file.delete()
  }

  private def error(ex: Throwable, uuid: String): Unit = {
    val path: Path = Paths.get("errors", s"$uuid.txt")

    Files.createDirectories(path.getParent)
    Files.writeString(path, ex.getMessage)
  }
}
