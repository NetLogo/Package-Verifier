FROM ubuntu:latest

SHELL [ "/bin/bash", "-c" ]

RUN apt update && \
    apt install -y curl zip unzip

ENV JAVA_VERSION=21.0.13.1+2-zulu

RUN curl -s "https://get.sdkman.io?ci=true" | bash && \
    source "/root/.sdkman/bin/sdkman-init.sh" && \
    sdk install java "$JAVA_VERSION"

ENV PATH="$PATH:/root/.sdkman/candidates/java/$JAVA_VERSION/bin"

RUN curl -L https://github.com/sbt/sbt/releases/download/v1.10.1/sbt-1.10.1.zip -o sbt.zip && \
    unzip -d /root sbt.zip && \
    rm sbt.zip

ENV PATH="$PATH:/root/sbt/bin"

ENV NVM_DIR=/root/nvm
ENV NODE_VERSION=24.22.1

RUN mkdir -p "$NVM_DIR"

RUN curl -o- "https://raw.githubusercontent.com/nvm-sh/nvm/v0.40.4/install.sh" | bash && \
    source "$NVM_DIR/nvm.sh" && \
    nvm install "$NODE_VERSION" && \
    npm -g install serve

ENV PATH="$PATH:$NVM_DIR/versions/node/v$NODE_VERSION/bin"

COPY package.json package-lock.json tsconfig.json /
COPY server /server
COPY verifier /verifier

RUN npm install && \
    npm run build

EXPOSE 4242

ENTRYPOINT [ "sh", "-c", "npm run serve" ]
