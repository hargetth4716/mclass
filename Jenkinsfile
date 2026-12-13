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
    }
}
