plugins {
	`java-gradle-plugin`
}

repositories {
	maven("https://maven.kikugie.dev/releases")
	mavenCentral()
}

dependencies {
	compileOnly("dev.kikugie:stonecutter:0.10.1")
}

gradlePlugin {
	plugins {
		register("mod") {
			id = "structure-studio.mod"
			implementationClass = "com.ewanhowell.structurestudio.gradle.ModPlugin"
		}
	}
}
