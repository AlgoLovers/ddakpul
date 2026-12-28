package com.ddakpul.math.domain.common

import javax.inject.Qualifier

/**
 * CPU 집계용 디스패처. 앱에서는 `Dispatchers.Default`, 테스트에서는 테스트 디스패처를 넣는다.
 * UseCase가 `Dispatchers.Default`를 직접 쓰면 테스트가 끝난 뒤에도 진짜 워커 스레드가 남아
 * `Dispatchers.Main`을 건드리고, 무관한 다음 테스트가 가끔 실패한다.
 */
@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ComputationDispatcher
