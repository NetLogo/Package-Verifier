import { exec, type ExecException } from "child_process";
import { type Response } from "express";

import { type PackageInfo } from "./info.js";

interface VerifyRequest {
  info: PackageInfo;
  response: Response;
}

const queue: VerifyRequest[] = [];

let running = 0;

export function enqueue(info: PackageInfo, response: Response): void {
  queue.push({
    info,
    response
  });

  runQueue();
}

function runQueue(): void {
  if (running < 3) {
    const request: VerifyRequest | undefined = queue.shift();

    if (request) {
      running += 1;

      const name: string = `${request.info.name}-${request.info.version}`;
      const file: string = request.info.file;

      exec(`java -cp "build/jars/*" org.nlogo.verifier.Verifier "${name}" ${file}`, (error, stdout, stderr) => {
        finishExec(request.response, error, stdout, stderr);
      });
    }
  }
}

function finishExec(response: Response, error: ExecException | null, stdout: string, stderr: string): void {
  if (error) {
    response.status(500).json({
      result: stderr.trim()
    });
  } else if (stderr.length > 0) {
    response.status(422).json({
      result: stderr.trim()
    });
  } else {
    response.status(200).json({
      lockfile: stdout.trim()
    });
  }

  running -= 1;

  runQueue();
}
