# Development Version and Branch Handling

This document describes the branching strategy, versioning policy, and CI/CD workflows used in this project. All automation is implemented through GitHub Actions and follows the GitFlow model.

---

## Table of Contents

- [Branches](#branches)
- [Version Numbers](#version-numbers)
- [GitHub Action Workflows](#github-action-workflows)
  - [build.yml](#buildyml)
  - [merge-pr-tagged.yml](#merge-pr-taggedyml)
  - [create-release-on-master.yml](#create-release-on-masteryml)
  - [release.yml](#releaseyml)
- [How to Develop](#how-to-develop)

---

## Branches

The versioning policy of JUDO NG modules is based on [GitFlow](https://www.atlassian.com/git/tutorials/comparing-workflows/gitflow-workflow). Each branch type serves a specific purpose in the development and release lifecycle.

| Branch | Based on | Purpose |
|--------|----------|---------|
| **develop** | -- | Contains the latest development sources of the last active version |
| **feature/JNG-NUMBER_short_summary** | develop | Contains sources of new features that will be included in the last active version |
| **(release/)1_0_beta1** | develop | Release branches (the `release/` prefix is reserved for CI) |
| **bugfix/JNG-NUMBER_short_summary** | release branch | Bug fixes applied to a release branch during testing, before merging to master |
| **support/JNG-NUMBER_short_summary** | release branch | Minor changes supporting a previous release; merged back to the release branch on update |
| **hotfix/JNG-NUMBER_short_summary** | master | Urgent fixes applied to both release and master branches |
| **master** | -- | Contains the latest released sources of the last active version |

### Branching Model

The following diagram illustrates how branches relate to each other over time. Feature branches diverge from and merge back into develop. Release branches are cut from develop and eventually merge into master. Bugfix, support, and hotfix branches address issues on release or master branches.

```mermaid
flowchart LR
    subgraph master["master (chartreuse)"]
        direction LR
        m0(( )) --> m1(( )) --> m2(( )) --> m3(( ))
    end

    subgraph develop["develop (blue)"]
        direction LR
        d0(( )) --> d1(( )) --> d2(( )) --> d3(( )) --> d4(( )) --> d5(( )) --> d6(( )) --> d7(( ))
    end

    subgraph features["Feature branches (gold)"]
        direction LR
        f1_0(("JNG-1")) --> f1_1(( )) --> f1_2(( ))
        f2_0(("JNG-2")) --> f2_1(( ))
        f3_0(("JNG-3")) --> f3_1(( ))
    end

    subgraph releases["Release branches (cyan)"]
        direction LR
        r1_0(("1.0-beta1")) --> r1_1(( )) --> r1_2(( ))
        r2_0(("1.0-beta2")) --> r2_1(( )) --> r2_2(( )) --> r2_3(( ))
        r3_0(("1.1-beta1")) --> r3_1(( )) --> r3_2(( )) --> r3_3(( ))
    end

    subgraph fixes["Bugfix / Support / Hotfix"]
        direction LR
        bug(("bugfix/JNG-4")) --> bug1(( ))
        sup(("support/JNG-5")) --> sup1(( ))
        hot(("hotfix/JNG-6")) --> hot1(( ))
    end

    %% Feature branches from/to develop
    d0 -.->|branch| f2_0
    f2_1 -.->|merge| d1
    d0 -.->|branch| f1_0
    f1_2 -.->|merge| d2
    d2 -.->|branch| f3_0
    f3_1 -.->|merge| d3

    %% Release branches from develop
    d2 -.->|cut release| r1_0
    d3 -.->|cut release| r2_0
    d5 -.->|cut release| r3_0

    %% Bugfix on release
    r1_0 -.->|branch| bug
    bug1 -.->|merge| r1_2

    %% Support on release
    r2_0 -.->|branch| sup
    sup1 -.->|merge| r2_1

    %% Release merges to master and back to develop
    r1_2 -.->|merge| r2_2
    r2_3 -.->|merge| m1
    r2_3 -.->|merge| d5
    r3_3 -.->|merge| m3

    %% Hotfix from master
    m1 -.->|branch| hot
    hot1 -.->|merge| m2
    hot1 -.->|merge| d6
    hot1 -.->|merge| r3_1

    style master fill:#7fff00,color:#000
    style develop fill:#6495ed,color:#fff
    style features fill:#ffd700,color:#000
    style releases fill:#00ffff,color:#000
    style fixes fill:#ff6347,color:#fff
```

---

## Version Numbers

Version numbers follow [semantic versioning](https://semver.org/) conventions. The rules below govern when and how version numbers change across different branch types.

- **feature/ branches** -- Do not change version numbers when starting a feature branch.
- **develop branch** -- The 2nd number (minor) is increased when a release branch is cut from develop.
- **bugfix/ branches** -- Do not change version numbers. Bugfixes are applied on release branches during testing, before the release is merged to master.
- **support/ branches** -- The 3rd number (patch) is increased when the support branch is started. Support branches are merged back to the release branch when the update is released (without merging to master).
- **hotfix/ branches** -- The 4th number is increased when the hotfix branch is started. Hotfixes are applied to both release and master branches.

---

## GitHub Action Workflows

The CI/CD pipeline is composed of four interconnected GitHub Actions workflows. They form a chain: `build.yml` can trigger `merge-pr-tagged.yml`, which can trigger either `create-release-on-master.yml` or loop back to `build.yml`. The `release.yml` workflow is the manual entry point that kicks off the release process.

### build.yml

This is the primary build workflow. It runs on every push to develop and on pull requests targeting develop, master, increment, or release branches. It compiles the project, deploys artifacts to Nexus, creates version tags, and conditionally triggers downstream workflows or creates GitHub prereleases.

```mermaid
flowchart TD
    trigger["<b>Trigger</b><br/>Push on <b>develop</b> branch<br/>or PR on <b>develop</b>, <b>master</b>,<br/><b>increment/*</b>, <b>release/*</b> branch"]
    trigger --> check{Branch type?}

    check -->|"master, release/*"| ver1["Set <b>version</b><br/>from pom.xml<br/>(without -SNAPSHOT)"]
    check -->|"develop, increment/*"| ver2["Set <b>version</b><br/>major.minor.qualifier<br/>.date_commitId_branchName<br/>from pom.xml"]

    ver1 --> build["Build and deploy to Nexus"]
    ver2 --> build

    build --> tag["Create git tag<br/><b>v&lt;version&gt;</b>"]

    tag --> check2{"increment/* or<br/>release/* branch?"}
    check2 -->|Yes| mergeTag["Create tag<br/><b>merge-pr/&lt;version&gt;</b>"]
    mergeTag --> triggerMerge["Triggers<br/><b>merge-pr-tagged.yml</b>"]

    check2 -->|No| check3{"develop branch?"}
    check3 -->|Yes| changelog["Build changelog"]
    changelog --> prerelease["Create GitHub release<br/>(prerelease) with changelog"]

    check3 -->|No| done["End"]
    triggerMerge --> done
    prerelease --> done

    style trigger fill:#f9f0c0,stroke:#333
    style triggerMerge fill:#c0f0c0,stroke:#333
```

### merge-pr-tagged.yml

This workflow is triggered whenever a `merge-pr/*` tag is pushed. It inspects the version format to decide whether the PR should be merged to master (for a final release) or squashed back to develop (for an increment). After processing, it cleans up the merge-pr tag.

```mermaid
flowchart TD
    trigger["<b>Trigger</b><br/>Push on <b>merge-pr/*</b> tag"]
    trigger --> getVersion["Get <b>&lt;version&gt;</b><br/>from tag name"]

    getVersion --> check{"Version format?"}

    check -->|"major.minor.qualifier<br/>(release version)"| mergeMaster["Merge PR to <b>master</b>"]
    mergeMaster --> triggerRelease["Triggers<br/><b>create-release-on-master.yml</b>"]

    check -->|"Other format<br/>(increment version)"| squashDevelop["Squash PR to <b>develop</b>"]
    squashDevelop --> triggerBuild["Triggers<br/><b>build.yml</b>"]

    triggerRelease --> deleteTag["Delete tag<br/><b>merge-pr/&lt;version&gt;</b>"]
    triggerBuild --> deleteTag

    deleteTag --> done["End"]

    style trigger fill:#f9f0c0,stroke:#333
    style triggerRelease fill:#c0f0c0,stroke:#333
    style triggerBuild fill:#c0f0c0,stroke:#333
```

### create-release-on-master.yml

This workflow runs when code is pushed to master (typically after a release PR is merged). It reads the version from the associated tag, generates a changelog, and creates a GitHub release marked as the latest release.

```mermaid
flowchart TD
    trigger["<b>Trigger</b><br/>Push on <b>master</b> branch"]
    trigger --> getVersion["Get <b>&lt;version&gt;</b><br/>from tag name"]
    getVersion --> changelog["Build changelog"]
    changelog --> release["Create <b>GitHub release</b><br/>(latest) with changelog"]
    release --> done["End"]

    style trigger fill:#f9f0c0,stroke:#333
```

### release.yml

This is a manually triggered workflow that initiates the release process. An operator provides a version (or `'auto'` to derive it from the POM). The workflow creates two pull requests: one targeting master with the release version and one targeting develop with the next development version. Both PRs trigger the build workflow.

```mermaid
flowchart TD
    trigger["<b>Trigger</b><br/>Manually triggered with<br/><b>given version</b><br/>('auto' or major.minor.qualifier)"]

    trigger --> check{"Given version<br/>is 'auto'?"}

    check -->|Yes| auto["Set <b>release version</b><br/>from pom.xml<br/>(without -SNAPSHOT)"]
    check -->|No| manual["Set <b>release version</b><br/>to given version"]

    auto --> nextVer["Set <b>next version</b><br/>= release qualifier + 1"]
    manual --> nextVer

    nextVer --> prMaster["Create PR on <b>master</b><br/>with <b>release version</b>"]
    prMaster --> triggerBuild1["Triggers <b>build.yml</b>"]

    nextVer --> prDevelop["Create PR on <b>develop</b><br/>with <b>next version</b>"]
    prDevelop --> triggerBuild2["Triggers <b>build.yml</b>"]

    triggerBuild1 --> done["End"]
    triggerBuild2 --> done

    style trigger fill:#f9f0c0,stroke:#333
    style triggerBuild1 fill:#c0f0c0,stroke:#333
    style triggerBuild2 fill:#c0f0c0,stroke:#333
```

---

## How to Develop

For issue tracking we use [JIRA](https://blackbelt.atlassian.net/jira/dashboards).

> **Important:** There is no commit without a ticket number.

Every pull request and commit must include a JIRA ticket reference in the format `JNG-xxx`.
