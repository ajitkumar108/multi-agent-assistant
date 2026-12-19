[35m.gitignore[m[36m:[m# other [1;31msecret[ms
[35mbackend/README.md[m[36m:[m  base-url: https://<your-resource>.services.ai.[1;31mazure.com[m/openai/v1
[35mbackend/README.md[m[36m:[m  [1;31mapi-key[m: ${AZURE_OPENAI_API_KEY}
[35mbackend/README.md[m[36m:[m`base-url` is the endpoint, `[1;31mapi-key[m` is the [1;31msecret[m (use the environment variable), and `model` must be your Azure deployment name. `completions-path` avoids a doubled `/v1` because the base URL already ends in `/openai/v1`. A 404 on the first call usually means a wrong deployment name or path.
[35mbackend/README.md[m[36m:[m  base-url: ${SERVICENOW_URL:}          # https://<your-instance>.[1;31mservice-now.com[m
[35mbackend/README.md[m[36m:[m  [1;31mpassword[m: ${SERVICENOW_[1;31mPASSWORD[m:}
[35mbackend/README.md[m[36m:[m  bearer-[1;31mtoken[m: ${SERVICENOW_[1;31mTOKEN[m:}    # optional: OAuth [1;31mtoken[m, used instead of username/[1;31mpassword[m
[35mbackend/README.md[m[36m:[m$env:SERVICENOW_URL="https://dev12345.[1;31mservice-now.com[m"
[35mbackend/README.md[m[36m:[m$env:SERVICENOW_[1;31mPASSWORD[m="your-[1;31mpassword[m"
[35mbackend/README.md[m[36m:[mexport SERVICENOW_URL=https://dev12345.[1;31mservice-now.com[m SERVICENOW_USERNAME=your-user SERVICENOW_[1;31mPASSWORD[m=your-[1;31mpassword[m
[35mbackend/README.md[m[36m:[mThis follows the standard ServiceNow Table API with Basic or Bearer auth. If your Jupyter calls differ (different endpoint, custom table, OAuth [1;31mtoken[m flow, extra headers or fields), the only file to change is `servicenow/ServiceNowClient.java` (HTTP) and the field whitelists in the `Snow*Tool` classes.
[35mbackend/README.md[m[36m:[mAuthentication and rate limiting (protect `/api/kb/ingest`), conversation memory, metrics and tracing, a routing test set in CI, an approval screen for queued refunds, streaming of answer [1;31mtoken[ms.
[35mbackend/src/main/java/com/example/agents/api/KnowledgeIngestController.java[m[36m:[mimport org.springframework.ai.transformer.splitter.[1;31mToken[mTextSplitter;
[35mbackend/src/main/java/com/example/agents/api/KnowledgeIngestController.java[m[36m:[m        List<Document> chunks = new [1;31mToken[mTextSplitter()
[35mbackend/src/main/java/com/example/agents/servicenow/ServiceNowClient.java[m[36m:[m        String auth = !props.bearer[1;31mToken[m().isBlank()
[35mbackend/src/main/java/com/example/agents/servicenow/ServiceNowClient.java[m[36m:[m                ? "Bearer " + props.bearer[1;31mToken[m()
[35mbackend/src/main/java/com/example/agents/servicenow/ServiceNowClient.java[m[36m:[m                        .encodeToString((props.username() + ":" + props.[1;31mpassword[m()).getBytes(StandardCharsets.UTF_8));
[35mbackend/src/main/java/com/example/agents/servicenow/ServiceNowProperties.java[m[36m:[m        String baseUrl,          // e.g. https://dev12345.[1;31mservice-now.com[m
[35mbackend/src/main/java/com/example/agents/servicenow/ServiceNowProperties.java[m[36m:[m        String [1;31mpassword[m,         // basic auth
[35mbackend/src/main/java/com/example/agents/servicenow/ServiceNowProperties.java[m[36m:[m        String bearer[1;31mToken[m,      // optional: OAuth access [1;31mtoken[m. If set it is used instead of basic auth
[35mbackend/src/main/java/com/example/agents/servicenow/ServiceNowProperties.java[m[36m:[m        [1;31mpassword[m = [1;31mpassword[m == null ? "" : [1;31mpassword[m;
[35mbackend/src/main/java/com/example/agents/servicenow/ServiceNowProperties.java[m[36m:[m        bearer[1;31mToken[m = bearer[1;31mToken[m == null ? "" : bearer[1;31mToken[m;
[35mbackend/src/main/java/com/example/agents/servicenow/ServiceNowProperties.java[m[36m:[m        return !baseUrl.isBlank() && (!bearer[1;31mToken[m.isBlank() || !username.isBlank());
[35mbackend/src/main/java/com/example/agents/tool/WebSearchTool.java[m[36m:[m    @Value("${tools.web-search.[1;31mapi-key[m:}")
[35mbackend/src/main/java/com/example/agents/tool/WebSearchTool.java[m[36m:[m            return "Web search is not configured (set tools.web-search.[1;31mapi-key[m). Tell the user you cannot browse right now.";
[35mbackend/src/main/resources/application.yml.example[m[36m:[m      base-url: https://rag-usecase-resource.services.ai.[1;31mazure.com[m/openai/v1
[35mbackend/src/main/resources/application.yml.example[m[36m:[m      [1;31mapi-key[m: 7INy0hC60w9WaYYNNGVaW5AOfHwyGm7e73vj22jENNRSXGpztvsJJQQJ99CKAC77bzfXJ3w3AAAAACOGUJZw
[35mbackend/src/main/resources/application.yml.example[m[36m:[m    [1;31mapi-key[m: ${TAVILY_API_KEY:}
[35mbackend/src/main/resources/application.yml.example[m[36m:[m  base-url: https://dev520875.[1;31mservice-now.com[m            # e.g. https://dev12345.[1;31mservice-now.com[m
[35mbackend/src/main/resources/application.yml.example[m[36m:[m  [1;31mpassword[m: np7ZV@/Ni5lJ
[35mbackend/src/main/resources/application.yml.example[m[36m:[m  bearer-[1;31mtoken[m: ${SERVICENOW_[1;31mTOKEN[m:}        # optional OAuth [1;31mtoken[m; if set it is used instead of username/[1;31mpassword[m
[35mbackend/src/test/java/com/example/agents/servicenow/ServiceNowToolsTest.java[m[36m:[m        public String recordUrl(String sysId) { return "https://x.[1;31mservice-now.com[m/nav_to.do?uri=incident.do?sys_id=" + sysId; }
[35mbackend/src/test/java/com/example/agents/servicenow/ServiceNowToolsTest.java[m[36m:[m        var props = new ServiceNowProperties("https://x.[1;31mservice-now.com[m", "u", "p", "", "incident", 15, null);
[35mfrontend/package-lock.json[m[36m:[m    "node_modules/js-[1;31mtoken[ms": {
[35mfrontend/package-lock.json[m[36m:[m      "resolved": "https://registry.npmjs.org/js-[1;31mtoken[ms/-/js-[1;31mtoken[ms-4.0.0.tgz",
[35mfrontend/package-lock.json[m[36m:[m        "js-[1;31mtoken[ms": "^3.0.0 || ^4.0.0"
