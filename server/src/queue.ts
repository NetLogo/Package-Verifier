import { exec, type ExecException } from "child_process";
import { randomUUID } from "crypto";
import { type Response } from "express";
import { existsSync, readFileSync, rmSync } from "fs";

import { type PackageInfo } from "./info.js";

interface VerifyRequest {
  info: PackageInfo;
  response: Response;
  uuid: string;
}

const queue: VerifyRequest[] = [];

let running = 0;

export function enqueue(info: PackageInfo, response: Response): void {
  queue.push({
    info,
    response,
    uuid: randomUUID().toString()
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
      const uuid: string = request.uuid;

      exec(`java -cp "build/jars/*" org.nlogo.verifier.Verifier "${name}" "${file}" ${uuid}`, (error, stdout) => {
        finishExec(request, error, stdout);
      });
    }
  }
}

function finishExec(request: VerifyRequest, error: ExecException | null, stdout: string): void {
  const errorPath: string = `errors/${request.uuid}.txt`;

  let errorText = "";

  if (existsSync(errorPath)) {
    errorText = readFileSync(errorPath).toString().trim();

    rmSync(errorPath);
  }

  if (error) {
    request.response.status(500).json({
      result: errorText
    });
  } else if (errorText.length > 0) {
    request.response.status(422).json({
      result: errorText
    });
  } else {
    request.response.status(200).json({
      lockfile: stdout.trim()
    });
  }

  running -= 1;

  runQueue();
}
