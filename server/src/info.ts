export interface PackageInfo {
  name: string;
  version: string;
  file: string;
}

export function getInfo(body: any, file: Express.Multer.File | undefined): PackageInfo | undefined {
  if (!file || file.mimetype != "application/zip") {
    return undefined;
  }

  const name: string | undefined = checkName(body["name"]);
  const version: string | undefined = checkVersion(body["version"]);

  if (!name || !version) {
    return undefined;
  }

  return {
    name,
    version,
    file: file.path
  };
}

function checkName(name: string | undefined): string | undefined {
  if (!name || /[\s/\\]/.test(name)) {
    return undefined;
  }

  return name;
}

function checkVersion(version: string | undefined): string | undefined {
  if (!version || !/^(\d+)\.(\d+)\.(\d+)$/.test(version)) {
    return undefined;
  }

  return version;
}
