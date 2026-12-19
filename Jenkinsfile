pipeline {
  agent any
  stages {
    stage('Checkout') {
      steps { checkout scm }
    }
    stage('Build') {
      steps { sh 'mvn -q -DskipTests package' }
    }
    stage('Unit & Lint') {
      steps { sh 'mvn -q test' }
    }
    stage('Contract Tests') {
      steps {
        echo 'Run Newman/Postman here (stub)'
      }
    }
    stage('Security Scan') {
      steps {
        echo 'Run SAST/DAST here (stub)'
      }
    }
    stage('Package & Publish') {
      steps { archiveArtifacts artifacts: 'target/*.jar', fingerprint: true }
    }
  }
  post {
    always { junit 'target/surefire-reports/*.xml' }
  }
}
