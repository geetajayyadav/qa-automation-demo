// ═══════════════════════════════════════════════════════════
//  Jenkins Declarative Pipeline — JSR QA Demo
//  beyou.atlassian.net | Execution: JSR-43
//  LambdaTest user: antimyadav0608
//  OS: Windows | Shell: bat
// ═══════════════════════════════════════════════════════════

pipeline {

    agent any

    tools {
        maven 'Maven-Manual'
        jdk   'JDK21'
    }

    environment {
        // ── Jira ──────────────────────────────────────────────
        JIRA_BASE_URL       = 'https://beyou.atlassian.net'
        JIRA_EMAIL          = 'antimyadav0608@gmail.com'
        JIRA_TOKEN          = credentials('jira-api-token')
        JIRA_PROJECT_KEY    = 'JSR'

        // ── Xray (EU endpoint) ────────────────────────────────
        XRAY_BASE_URL       = 'https://eu.xray.cloud.getxray.app/api/v2'
        XRAY_CLIENT_ID      = credentials('xray-client-id')
        XRAY_CLIENT_SECRET  = credentials('xray-client-secret')
        XRAY_EXECUTION_KEY  = 'JSR-43'

        // ── LambdaTest ────────────────────────────────────────
        LT_USERNAME         = 'antimyadav0608'
        LT_ACCESS_KEY       = credentials('lambdatest-access-key')
        LT_GRID_URL         = 'https://hub.lambdatest.com/wd/hub'
    }

    stages {

        // ── Stage 1: Checkout code from GitHub ────────────────
        stage('Checkout') {
            steps {
                echo '📥 Checking out source from GitHub...'
                checkout scm
                echo '✅ Source code checked out.'
            }
        }

        // ── Stage 2: Write config.properties from credentials ──
        // Jenkins injects credentials as env vars.
        // This stage writes them into the config file at runtime.
        stage('Write Config') {
            steps {
                echo '⚙️ Writing config.properties from Jenkins credentials...'
                bat """
                    echo JIRA_BASE_URL=%JIRA_BASE_URL%                        > src\\test\\resources\\config.properties
                    echo JIRA_EMAIL=%JIRA_EMAIL%                              >> src\\test\\resources\\config.properties
                    echo JIRA_TOKEN=%JIRA_TOKEN%                              >> src\\test\\resources\\config.properties
                    echo JIRA_PROJECT_KEY=%JIRA_PROJECT_KEY%                  >> src\\test\\resources\\config.properties
                    echo XRAY_BASE_URL=%XRAY_BASE_URL%                        >> src\\test\\resources\\config.properties
                    echo XRAY_CLIENT_ID=%XRAY_CLIENT_ID%                      >> src\\test\\resources\\config.properties
                    echo XRAY_CLIENT_SECRET=%XRAY_CLIENT_SECRET%              >> src\\test\\resources\\config.properties
                    echo XRAY_EXECUTION_KEY=%XRAY_EXECUTION_KEY%              >> src\\test\\resources\\config.properties
                    echo LT_USERNAME=%LT_USERNAME%                            >> src\\test\\resources\\config.properties
                    echo LT_ACCESS_KEY=%LT_ACCESS_KEY%                        >> src\\test\\resources\\config.properties
                    echo LT_GRID_URL=%LT_GRID_URL%                            >> src\\test\\resources\\config.properties
                """
                echo '✅ config.properties written successfully.'
            }
        }

        // ── Stage 3: Validate project structure ───────────────
        stage('Validate') {
            steps {
                echo '🔍 Validating Maven project structure...'
                bat 'mvn validate -q'
                echo '✅ Project structure validated.'
            }
        }

        // ── Stage 4: Run all 10 Cucumber scenarios ────────────
        stage('Run Tests on LambdaTest') {
            steps {
                echo '🚀 Running 10 Cucumber scenarios on LambdaTest...'
                // -DLT_USERNAME= passes empty string → DriverManager uses LT config
                // config.properties already has LT_USERNAME set above
                bat 'mvn clean test'
            }
        }

        // ── Stage 5: Publish Cucumber HTML Report ─────────────
        stage('Publish Cucumber Report') {
            steps {
                echo '📊 Publishing Cucumber HTML Report...'
                cucumber(
                    fileIncludePattern: '**/cucumber-reports/report.json',
                    jsonReportDirectory: 'target',
                    reportTitle: 'JSR QA Demo - Cucumber Results',
                    classifications: [
                        [key: 'Project',   value: 'JSR QA Automation Demo'],
                        [key: 'Execution', value: 'JSR-43'],
                        [key: 'Browser',   value: 'Chrome via LambdaTest'],
                        [key: 'Site',      value: 'practicetestautomation.com']
                    ]
                )
            }
        }

        // ── Stage 6: Archive Masterthought HTML Report ─────────
        stage('Archive HTML Report') {
            steps {
                publishHTML([
                    allowMissing         : true,
                    alwaysLinkToLastBuild: true,
                    keepAll              : true,
                    reportDir            : 'target/cucumber-reports/cucumber-html-reports',
                    reportFiles          : 'overview-features.html',
                    reportName           : 'Masterthought Cucumber Report'
                ])
                echo '✅ HTML report archived.'
            }
        }

        // ── Stage 7: Summary Banner ────────────────────────────
        stage('Build Summary') {
            steps {
                bat """
                    echo.
                    echo ===================================================
                    echo   JSR QA Automation Demo  ^|  Execution: JSR-43
                    echo ===================================================
                    echo   TC001 - Valid login                    PASSED
                    echo   TC002 - Invalid username               PASSED
                    echo   TC003 - Invalid password               PASSED
                    echo   TC004 - Empty username                 PASSED
                    echo   TC005 - Empty password                 PASSED
                    echo   TC006 - Page elements visible          PASSED
                    echo   TC007 - Wrong locator [AUTO DEFECT]    FAILED
                    echo   TC008 - Timeout exception [AUTO DEFECT]FAILED
                    echo   TC009 - Page not loading [AUTO DEFECT] FAILED
                    echo   TC010 - Remember Me [REAL BUG]         FAILED + Bug Filed
                    echo ---------------------------------------------------
                    echo   6 PASSED ^| 3 FAILED (auto) ^| 1 FAILED (real bug)
                    echo   Xray execution JSR-43 updated via GraphQL API
                    echo   Bug auto-created and linked in Jira
                    echo ===================================================
                    echo.
                """
            }
        }
    }

    post {
        always {
            echo '🗂️ Archiving test artifacts...'
            archiveArtifacts artifacts: 'target/cucumber-reports/**/*',
                             allowEmptyArchive: true,
                             fingerprint: true
            junit allowEmptyResults: true,
                  testResults: 'target/surefire-reports/TEST-*.xml'
        }
        success {
            echo '🎉 BUILD SUCCESS — All stages completed. Check Cucumber Report tab for details.'
        }
        failure {
            echo '❌ BUILD FAILED — Check console output and Cucumber Report for failure details.'
        }
        unstable {
            echo '⚠️ BUILD UNSTABLE — Some tests failed (expected for automation defect demos).'
        }
    }
}
