# Policy Engine Service

A Spring Boot application for policy evaluation and management.

## Prerequisites

- Java 17 or later
- Maven 3.6 or later
- PostgreSQL
- MongoDB
- Kafka
- AWS Account (for SNS notifications)

## Setup

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd policy-Engine
   ```

2. **Set up environment variables**
   - Copy `.env.example` to `.env`:
     ```bash
     cp .env.example .env
     ```
   - Edit `.env` and fill in your AWS credentials and other configurations.

3. **Configure AWS Credentials**
   - Option 1: Using environment variables (recommended for local development)
     - Set the following environment variables:
       ```
       AWS_REGION=your_aws_region
       AWS_ACCESS_KEY_ID=your_access_key_id
       AWS_SECRET_ACCESS_KEY=your_secret_access_key
       ```
   - Option 2: Using AWS credentials file
     - Configure your AWS credentials file at `~/.aws/credentials` (Linux/Mac) or `%UserProfile%\.aws\credentials` (Windows)
     - Example:
       ```
       [default]
       aws_access_key_id=your_access_key_id
       aws_secret_access_key=your_secret_access_key
       ```

4. **Build the application**
   ```bash
   mvn clean install
   ```

5. **Run the application**
   ```bash
   mvn spring-boot:run
   ```

## Configuration

### Application Properties

Key configuration in `src/main/resources/application.yml`:

```yaml
# AWS Configuration
aws:
  region: ${AWS_REGION:us-east-1}  # Defaults to us-east-1 if not set
  access:
    key:
      id: ${AWS_ACCESS_KEY_ID:}    # From environment variable
  secret:
    access:
      key: ${AWS_SECRET_ACCESS_KEY:}  # From environment variable

# SNS Notification
notification:
  enabled: true
  sns:
    topic:
      arn: arn:aws:sns:us-east-1:<your-aws-account-id>:ComplyVault-Policy-Violations
```

## Security Best Practices

- Never commit actual credentials to version control
- Use IAM roles when deploying to AWS (EC2, ECS, EKS, etc.)
- For local development, use environment variables or AWS credentials file
- Rotate your AWS access keys regularly
- Follow the principle of least privilege when creating IAM policies

## Environment Variables

| Variable | Description | Required | Default |
|----------|-------------|:--------:|:-------:|
| `AWS_REGION` | AWS region | No | us-east-1 |
| `AWS_ACCESS_KEY_ID` | AWS access key | Yes* | - |
| `AWS_SECRET_ACCESS_KEY` | AWS secret key | Yes* | - |

*Required if not using IAM roles

## License

[Specify your license here]
