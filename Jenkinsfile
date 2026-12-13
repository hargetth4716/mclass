pipeline {
    agent any

    environment {
        IMAGE_NAME = "spring-app"
        CONTAINER_NAME = "spring-app"
        REMOTE_HOST = "172.31.44.23"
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
                sh './mvnw clean package -DskipTests'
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
                        scp -o StrictHostKeyChecking=no ${IMAGE_NAME}.tar ${REMOTE_USER}@${REMOTE_HOST}:/home/${REMOTE_USER}/
                        ssh -o StrictHostKeyChecking=no ${REMOTE_USER}@${REMOTE_HOST} '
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
                    echo "헬스체크 시작: http://${REMOTE_HOST}:8081/members"
                    for i in \$(seq 1 40); do
                        STATUS=\$(curl -s -o /dev/null -w '%{http_code}' http://${REMOTE_HOST}:8081/members || true)
                        echo "[\${i}/40] HTTP 상태 코드: \${STATUS}"
                        if [ "\${STATUS}" = "200" ]; then
                            echo "헬스체크 성공!"
                            exit 0
                        fi
                        sleep 3
                    done
                    echo "헬스체크 실패: 120초 내에 정상 응답(200)을 받지 못했습니다."
                    exit 1
                """
            }
        }
    }

    post {
        success {
            echo "배포 및 헬스체크가 정상적으로 완료되었습니다!"
        }
        failure {
            echo "파이프라인 또는 헬스체크에 실패했습니다. 운영 서버 컨테이너 로그를 확인합니다."
            sshagent([env.SSH_CREDENTIAL_ID]) {
                sh """
                    ssh -o StrictHostKeyChecking=no ${REMOTE_USER}@${REMOTE_HOST} 'docker logs --tail 50 ${CONTAINER_NAME} || true'
                """
            }
        }
        always {
            sh "rm -f ${IMAGE_NAME}.tar"
            echo "파이프라인 실행 종료 (빌드 번호: #${env.BUILD_NUMBER})"
        }
    }
}