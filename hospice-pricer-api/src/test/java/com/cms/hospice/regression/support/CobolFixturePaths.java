package com.cms.hospice.regression.support;

import java.nio.file.Path;

final class CobolFixturePaths {

    static final Path BILLFILE = Path.of("..", "hospice-pricer-cobol", "run", "BILLFILE");
    static final Path RATEFILE = Path.of("..", "hospice-pricer-cobol", "run", "RATEFILE");

    private CobolFixturePaths() {
    }
}