# ============================================================================
# Imagem da aplicação, em dois estágios.
#
# O primeiro compila com o JDK completo; o segundo carrega só o necessário
# para executar. A imagem final fica bem menor, o que encurta o tempo de
# publicação — relevante no plano gratuito, onde cada deploy reconstrói tudo.
# ============================================================================

# ── Estágio 1: compilação ───────────────────────────────────────────────
FROM eclipse-temurin:25-jdk AS build

WORKDIR /app

# As dependências mudam menos que o código: copiadas antes, o Docker
# reaproveita esta camada e não baixa tudo de novo a cada alteração.
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x ./mvnw && ./mvnw dependency:go-offline -B

COPY src ./src
RUN ./mvnw clean package -DskipTests -B

# ── Estágio 2: execução ─────────────────────────────────────────────────
FROM eclipse-temurin:25-jre

WORKDIR /app

# Usuário sem privilégios: se a aplicação for comprometida, o atacante não
# herda root dentro do contêiner.
RUN groupadd --system spring && useradd --system --gid spring spring

COPY --from=build /app/target/*.jar app.jar

# Pasta dos comprovantes. Em disco efêmero, o conteúdo se perde a cada
# publicação — ver a observação sobre isso no guia.
RUN mkdir -p /app/uploads/comprovantes && chown -R spring:spring /app

USER spring:spring

EXPOSE 8080

# ── Ajuste de memória ───────────────────────────────────────────────────
# O plano gratuito oferece 512 MB. Sem limite, a JVM calcula o heap pelo que
# enxerga da máquina hospedeira e estoura o contêiner. MaxRAMPercentage
# amarra o heap à memória do contêiner, deixando folga para metaspace,
# threads e buffers.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -Xss512k -XX:MaxMetaspaceSize=128m"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
