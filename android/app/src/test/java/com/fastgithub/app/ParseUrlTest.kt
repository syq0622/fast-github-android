package com.fastgithub.app

import com.fastgithub.app.data.GitHubApi
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ParseUrlTest {
    @Test fun plainUrl() {
        val r = GitHubApi.parseRepoUrl("https://github.com/microsoft/vscode")!!
        assertEquals("microsoft", r.first)
        assertEquals("vscode", r.second)
    }

    @Test fun shareTextWithSentence() {
        val r = GitHubApi.parseRepoUrl("看看这个 https://github.com/microsoft/vscode 很棒")!!
        assertEquals("microsoft", r.first)
        assertEquals("vscode", r.second)
    }

    @Test fun tagUrl() {
        val r = GitHubApi.parseRepoUrl("https://github.com/a/b/releases/tag/v1.2.3")!!
        assertEquals("v1.2.3", r.third)
    }

    @Test fun bareOwnerRepo() {
        val r = GitHubApi.parseRepoUrl("octocat/Hello-World")!!
        assertEquals("octocat", r.first)
        assertEquals("Hello-World", r.second)
    }

    @Test fun rejectGarbage() {
        assertNull(GitHubApi.parseRepoUrl("随便说点什么"))
        assertNull(GitHubApi.parseRepoUrl("看看这个 github.com 很棒"))
        assertNull(GitHubApi.parseRepoUrl("https://github.com/只有中文/仓库"))
    }

    @Test fun stripGitSuffix() {
        val r = GitHubApi.parseRepoUrl("https://github.com/a/b.git")!!
        assertEquals("b", r.second)
    }
}
