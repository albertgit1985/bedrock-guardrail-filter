# Bedrock Guardrail Filter

封装 Amazon Bedrock `ApplyGuardrail` API，一行代码完成内容过滤 + 结构化日志写入。

---

## 功能

- 调用 ApplyGuardrail API 对文本进行安全过滤（支持 Input/Output 两种方向）
- 支持两种日志写入方式（可同时启用）：
  - **S3** — 长期存储，对接 Athena/QuickSight 分析
  - **CloudWatch Logs** — 实时监控，对接 Dashboard + Logs Insights
- 扁平化关键字段，便于 SQL / Logs Insights 查询
- 支持所有策略类型：Content、Topic、Word、SensitiveInformation、ContextualGrounding
- 自动创建 CloudWatch Log Group 和 Log Stream

---

## 环境要求

- Java 11+
- Maven 3.6+
- AWS SDK for Java v2（依赖已在 pom.xml 中配置）

---

## 编译

```bash
cd bedrock-guardrail-filter
mvn clean package -DskipTests
```

安装到本地 Maven 仓库供其他项目引用：

```bash
mvn clean install -DskipTests
```

```xml
<dependency>
    <groupId>com.aws.guardrail</groupId>
    <artifactId>bedrock-guardrail-filter</artifactId>
    <version>1.0.0</version>
</dependency>
```

---

## 使用方法

### 必填参数

| 参数 | 说明 | 示例 |
|------|------|------|
| `guardrailId` | Guardrail ID 或 ARN | `"sr1byxyle8ko"` |
| `guardrailVersion` | 版本号 | `"DRAFT"` 或 `"1"` |
| `region` | AWS Region | `Region.EU_WEST_2` |
| `credentialsProvider` | AWS 凭证 | 见下方示例 |

### 可选参数

| 参数 | 默认值 | 说明 |
|------|--------|------|
| `enableS3Logging` | `true` | 启用 S3 日志写入 |
| `s3Bucket` | — | S3 桶名（S3 logging 启用时必填） |
| `s3Prefix` | `"guardrail-logs"` | S3 key 前缀 |
| `enableCloudWatchLogging` | `false` | 启用 CloudWatch Logs 写入 |
| `logGroupName` | `"/app/guardrail-assessments"` | CW Log Group（自动创建） |
| `logStreamName` | `"guardrail-assessments"` | CW Log Stream（自动创建） |
| `outputScope` | `FULL` | `FULL` 返回所有评分，`INTERVENTIONS` 仅返回触发项 |

---

### 示例 1：仅 CloudWatch Logs（推荐用于实时监控看板）

```java
import com.aws.guardrail.filter.BedrockGuardrail;
import com.aws.guardrail.filter.GuardrailResult;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;

try (BedrockGuardrail guardrail = BedrockGuardrail.builder()
        .guardrailId("sr1byxyle8ko")
        .guardrailVersion("DRAFT")
        .region(Region.EU_WEST_2)
        .credentialsProvider(DefaultCredentialsProvider.create())
        .enableS3Logging(false)
        .enableCloudWatchLogging(true)
        .logGroupName("/app/guardrail-assessments")
        .build()) {

    GuardrailResult result = guardrail.filterInput("用户输入文本");

    if (result.isIntervened()) {
        System.out.println("拦截原因: " + result.getActionReason());
        System.out.println("输出内容: " + result.getOutputText());
    }
}
```

### 示例 2：仅 S3（适合长期存储 + Athena 分析）

```java
try (BedrockGuardrail guardrail = BedrockGuardrail.builder()
        .guardrailId("sr1byxyle8ko")
        .guardrailVersion("DRAFT")
        .region(Region.EU_WEST_2)
        .credentialsProvider(DefaultCredentialsProvider.create())
        .s3Bucket("guardrails-logs-eu-west-2")
        .enableCloudWatchLogging(false)
        .build()) {

    GuardrailResult result = guardrail.filterInput("some text");
}
```

### 示例 3：S3 + CloudWatch Logs 双写

```java
try (BedrockGuardrail guardrail = BedrockGuardrail.builder()
        .guardrailId("sr1byxyle8ko")
        .guardrailVersion("DRAFT")
        .region(Region.EU_WEST_2)
        .credentialsProvider(DefaultCredentialsProvider.create())
        .s3Bucket("guardrails-logs-eu-west-2")
        .enableS3Logging(true)
        .enableCloudWatchLogging(true)
        .logGroupName("/app/guardrail-assessments")
        .build()) {

    GuardrailResult result = guardrail.filterInput("some text");
}
```

### 凭证方式

```java
// 默认凭证链（环境变量 / profile / EC2 Role）
DefaultCredentialsProvider.create()

// AK/SK
StaticCredentialsProvider.create(
    AwsBasicCredentials.create("YOUR_AK", "YOUR_SK"))

// 指定 Profile
ProfileCredentialsProvider.create("your-profile")
```

---

## GuardrailResult 返回值

| 方法 | 返回类型 | 说明 |
|------|----------|------|
| `getAction()` | String | `"NONE"` 或 `"GUARDRAIL_INTERVENED"` |
| `isIntervened()` | boolean | 是否被拦截/脱敏 |
| `getActionReason()` | String | 拦截原因 |
| `getOutputText()` | String | 输出文本（拦截消息或脱敏后内容） |
| `getLatencyMs()` | double | API 调用延迟（ms） |
| `getRawResponse()` | ApplyGuardrailResponse | 原始 SDK 响应 |

---

## IAM 权限要求

```json
{
    "Version": "2012-10-17",
    "Statement": [
        {
            "Effect": "Allow",
            "Action": "bedrock:ApplyGuardrail",
            "Resource": "arn:aws:bedrock:eu-west-2:*:guardrail/*"
        },
        {
            "Effect": "Allow",
            "Action": "s3:PutObject",
            "Resource": "arn:aws:s3:::your-bucket/*"
        },
        {
            "Effect": "Allow",
            "Action": [
                "logs:CreateLogGroup",
                "logs:CreateLogStream",
                "logs:PutLogEvents"
            ],
            "Resource": "arn:aws:logs:eu-west-2:*:*"
        }
    ]
}
```

按需保留 S3 或 CloudWatch Logs 相关权限。

---

## CloudWatch Dashboard

配套提供了 CloudWatch Dashboard `Bedrock-Guardrails-Monitor`，包含：

**Metrics 面板（Bedrock 自动采集）：**
- 调用量 & 拦截量
- 拦截率 %
- 延迟 Avg / P95 / P99
- 按策略类型拦截分布（Content / Topic / Word / SensitiveInfo）
- Input vs Output 调用量

**Logs Insights 面板（应用日志）：**
- 每小时拦截率统计
- 拦截策略类型分布（饼图）
- 最近被拦截的内容详情
- 延迟趋势 Avg / P95 / P99

Dashboard JSON 见 `dashboard.json`，部署命令：

```bash
aws cloudwatch put-dashboard \
  --dashboard-name "Bedrock-Guardrails-Monitor" \
  --dashboard-body file://dashboard.json \
  --region eu-west-2
```

---

## S3 日志格式

Hive 分区结构，可直接对接 Athena：

```
s3://your-bucket/guardrail-logs/year=2026/month=08/day=25/hour=08/20260825_xxx.json
```

### Athena 建表

```sql
CREATE EXTERNAL TABLE guardrail_assessments (
    timestamp                         bigint,
    date                              string,
    hour                              string,
    guardrail_id                      string,
    guardrail_version                 string,
    source                            string,
    input_text                        string,
    action                            string,
    action_reason                     string,
    output_text                       string,
    latency_ms                        double,
    assessments_json                  string,
    content_policy_triggered          boolean,
    content_policy_type               string,
    content_policy_confidence         string,
    content_policy_strength           string,
    topic_policy_triggered            boolean,
    topic_policy_name                 string,
    word_policy_triggered             boolean,
    word_policy_match                 string,
    sensitive_info_triggered          boolean,
    sensitive_info_type               string,
    contextual_grounding_triggered    boolean,
    contextual_grounding_score        double,
    usage                             map<string, int>
)
PARTITIONED BY (year string, month string, day string, hour_part string)
ROW FORMAT SERDE 'org.openx.data.jsonserde.JsonSerDe'
LOCATION 's3://your-bucket/guardrail-logs/'
TBLPROPERTIES (
    'projection.enabled' = 'true',
    'projection.year.type' = 'enum',
    'projection.year.values' = '2024,2025,2026,2027,2028,2029,2030',
    'projection.month.type' = 'integer', 'projection.month.range' = '1,12', 'projection.month.digits' = '2',
    'projection.day.type' = 'integer', 'projection.day.range' = '1,31', 'projection.day.digits' = '2',
    'projection.hour_part.type' = 'integer', 'projection.hour_part.range' = '0,23', 'projection.hour_part.digits' = '2',
    'storage.location.template' = 's3://your-bucket/guardrail-logs/year=${year}/month=${month}/day=${day}/hour=${hour_part}/'
);
```

---

## 项目结构

```
bedrock-guardrail-filter/
├── pom.xml
├── README.md
├── dashboard.json                   # CloudWatch Dashboard 定义
└── src/main/java/com/aws/guardrail/filter/
    ├── BedrockGuardrail.java        # 入口类（Builder 模式）
    ├── GuardrailConfig.java         # 配置类
    ├── GuardrailFilter.java         # API 调用 + 日志分发
    ├── GuardrailResult.java         # 过滤结果
    ├── GuardrailLogRecord.java      # 结构化日志记录
    └── logging/                     # 日志写入层
        ├── LogRecordBuilder.java    # 响应解析 + 策略提取
        ├── S3LogWriter.java         # S3 写入（Hive 分区）
        └── CloudWatchLogWriter.java # CloudWatch Logs 写入
```
