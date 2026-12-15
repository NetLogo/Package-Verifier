import cors from "cors";
import express, { type Express, type Request, type Response } from "express";
import multer, { diskStorage, type Multer } from "multer";
import { env } from "process";

import { getInfo, type PackageInfo } from "./info.js";
import { enqueue } from "./queue.js";

const port: number = parseInt(`${env["PV_PORT"]}`);

const server: Express = express();
const mult: Multer = multer({
  storage: diskStorage({
    filename: (_, file: Express.Multer.File, callback: (error: null, filename: string) => any) => {
      callback(null, file.originalname);
    }
  })
});

server.use(express.json({
  limit: "16mb"
}));

server.use(cors({
  origin: env["PV_ALLOWED_ORIGINS"]?.split(",")
}));

server.post("/verify", mult.single("package"), (request: Request, response: Response) => {
  const info: PackageInfo | undefined = getInfo(request.body, request.file);

  if (!info) {
    response.status(400).send();

    return;
  }

  enqueue(info, response);
});

server.get("/health", (_, response: Response) => {
  response.status(200).send();
});

server.listen(port, () => {
  console.log(`Server listening on port ${port}`);
});
