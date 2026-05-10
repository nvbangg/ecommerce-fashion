import 'package:flutter_bloc/flutter_bloc.dart';
import 'package:flutter_fe/data/dto/user/user_update_avatar_request.dart';
import 'package:flutter_fe/data/services/user_api.dart';
import 'user_event.dart';
import 'user_state.dart';

class UserBloc extends Bloc<UserEvent, UserState> {
  final UserApi api;

  UserBloc(this.api) : super(UserInitial()) {
    on<LoadProfile>(_onLoadProfile);
    on<UpdateProfile>(_onUpdateProfile);
    on<ChangePassword>(_onChangePassword);
    on<UpdateAvatar>(_onUpdateAvatar);
    on<DeleteAccount>(_onDeleteAccount);
  }

  Future<void> _onLoadProfile(
    LoadProfile event,
    Emitter<UserState> emit,
  ) async {
    emit(UserLoading());
    try {
      final user = await api.getProfile();
      emit(UserLoaded(user));
    } catch (e) {
      emit(UserError(e.toString()));
    }
  }

  Future<void> _onUpdateProfile(
    UpdateProfile event,
    Emitter<UserState> emit,
  ) async {
    emit(UserLoading());
    try {
      final user = await api.updateProfile(event.request);
      emit(UserLoaded(user));
    } catch (e) {
      emit(UserError(e.toString()));
    }
  }

  Future<void> _onChangePassword(
    ChangePassword event,
    Emitter<UserState> emit,
  ) async {
    emit(UserLoading());
    try {
      await api.changePassword(event.request);
      emit(UserLoaded(await api.getProfile()));
    } catch (e) {
      emit(UserError(e.toString()));
    }
  }

  Future<void> _onUpdateAvatar(
    UpdateAvatar event,
    Emitter<UserState> emit,
  ) async {
    emit(UserLoading());
    try {
      final req = UserUpdateAvatarRequest(event.imageFile);
      final user = await api.updateAvatar(req);
      emit(UserLoaded(user));
    } catch (e) {
      emit(UserError(e.toString()));
    }
  }

  Future<void> _onDeleteAccount(
    DeleteAccount event,
    Emitter<UserState> emit,
  ) async {
    emit(UserLoading());
    try {
      await api.deleteAccount();
      emit(UserDeleted());
    } catch (e) {
      emit(UserError(e.toString()));
    }
  }
}
