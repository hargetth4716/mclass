pipeline {
    agent any

    environment {
        IMAGE_NAME = "spring-app"
        CONTAINER_NAME = "spring-app"
        REMOTE_HOST = "13.238.100.63"
        REMOTE_USER = "ec2-user"
        SSH_CREDENTIAL_ID = "spring-server-ssh-key"
    }

    stages {
        stage('Checkout') {
            steps {
                checkout scm
            }
        }

        stage('Build JAR') {
            steps {
                sh 'chmod +x mvnw'
                sh './mvnw clean package'
            }
            post {
                always {
                    junit allowEmptyResults: true, testResults: 'target/surefire-reports/*.xml'
                }
            }
        }

        stage('Build & Save Docker Image') {
            steps {
                sh "docker build -t ${IMAGE_NAME}:latest ."
                sh "docker save -o ${IMAGE_NAME}.tar ${IMAGE_NAME}:latest"
            }
        }

        stage('Deploy to Production Server') {
            steps {
                sshagent([env.SSH_CREDENTIAL_ID]) {
                    sh """
                        scp -o StrictHostKeyChecking=no -o UserKnownHostsFile=/dev/null ${IMAGE_NAME}.tar ${REMOTE_USER}@${REMOTE_HOST}:/home/${REMOTE_USER}/
                        ssh -o StrictHostKeyChecking=no -o UserKnownHostsFile=/dev/null ${REMOTE_USER}@${REMOTE_HOST} '
                            docker load -i /home/${REMOTE_USER}/${IMAGE_NAME}.tar
                            docker stop ${CONTAINER_NAME} || true
                            docker rm ${CONTAINER_NAME} || true
                            docker run -d --name ${CONTAINER_NAME} -p 8081:8081 ${IMAGE_NAME}:latest
                            rm -f /home/${REMOTE_USER}/${IMAGE_NAME}.tar
                        '
                    """
                }
            }
        }

        stage('Health Check') {
            steps {
                sh """
                    for i in \$(seq 1 40); do
                        if curl -sf --max-time 5 -o /dev/null http://${REMOTE_HOST}:8081/members; then
                            echo "[OK] 애플리케이션 응답 확인 (\$i회차)"
                            exit 0
                        fi
                        echo "[WAIT] 응답 대기 중 (\$i/40)"
                        sleep 3
                    done
                    echo "[FAIL] 40회 확인하는 동안 정상 응답이 없습니다"
                    exit 1
                """
            }
        }
    }

    post {
        failure {
            sshagent([env.SSH_CREDENTIAL_ID]) {
                sh "ssh -o StrictHostKeyChecking=no -o UserKnownHostsFile=/dev/null ${REMOTE_USER}@${REMOTE_HOST} \"docker ps -a --filter name=${CONTAINER_NAME}; docker logs --tail 50 ${CONTAINER_NAME}\" || true"
            }
        }
        always {
            sh "rm -f ${IMAGE_NAME}.tar application-prod.properties"
        }
    }
}